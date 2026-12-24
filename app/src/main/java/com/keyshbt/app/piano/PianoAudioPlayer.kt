package com.keyshbt.app.piano

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

class PianoAudioPlayer(
    private val sampleRate: Int = 22050
) {
    private data class Voice(
        val slotIndex: Int,
        val midiNote: Int,
        val freq: Double,
        var phase: Double = 0.0,
        var env: Double = 0.0,
        @Volatile var releasing: Boolean = false,
        @Volatile var pendingRelease: Boolean = false,
        val velocity: Float = 0.85f
    )

    private val voices = ConcurrentHashMap<Int, Voice>()
    private val slotVolumes = ConcurrentHashMap<Int, Float>()
    private val slotExpressions = ConcurrentHashMap<Int, Float>()
    private val slotEnabled = ConcurrentHashMap<Int, Boolean>()
    private val slotSolo = ConcurrentHashMap<Int, Boolean>()
    private val running = AtomicBoolean(false)
    @Volatile var masterGain: Float = 0.8f
    @Volatile var brightness: Float = 0.5f
    @Volatile var pitchBendNormalized: Float = 0f
    @Volatile var timbrePreset: String = "Piano"

    @Volatile
    var sustainEnabled: Boolean = false
        set(value) {
            val wasEnabled = field
            field = value
            if (wasEnabled && !value) {
                voices.values.forEach { voice ->
                    if (voice.pendingRelease) {
                        voice.pendingRelease = false
                        voice.releasing = true
                    }
                }
            }
        }

    private var track: AudioTrack? = null
    private var thread: Thread? = null

    private fun voiceKey(slotIndex: Int, midiNote: Int): Int =
        slotIndex.coerceIn(0, 7) * 128 + midiNote.coerceIn(0, 127)

    fun start() {
        if (running.getAndSet(true)) return
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull()

        if (audioTrack == null || audioTrack.state != AudioTrack.STATE_INITIALIZED) {
            running.set(false)
            runCatching { audioTrack?.release() }
            return
        }

        track = audioTrack
        if (runCatching { audioTrack.play(); true }.getOrDefault(false).not()) {
            running.set(false)
            runCatching { audioTrack.release() }
            track = null
            return
        }

        thread = Thread({
            val buf = ShortArray(256)
            val twoPi = 2.0 * PI
            while (running.get()) {
                val active = voices.entries.toList()
                val anySolo = (0..7).any { slotSolo[it] == true }
                val bendRatio = 2.0.pow((pitchBendNormalized * 2.0) / 12.0)
                if (active.isEmpty()) {
                    buf.fill(0)
                    if (audioTrack.write(buf, 0, buf.size) < 0) break
                    continue
                }
                val preset = timbrePreset.lowercase()
                val isEp = "dx" in preset || "rhodes" in preset || "ep" in preset
                val isPad = "pad" in preset || "string" in preset || "choir" in preset
                val isBass = "bass" in preset || "baixo" in preset

                for (i in buf.indices) {
                    var mix = 0.0
                    for (entry in active) {
                        val current = voices[entry.key] ?: continue
                        val partEnabled = slotEnabled[current.slotIndex] != false
                        val partSolo = slotSolo[current.slotIndex] == true
                        if (!partEnabled || (anySolo && !partSolo)) continue
                        if (!current.releasing) {
                            current.env = (current.env + 0.02).coerceAtMost(1.0)
                        } else {
                            current.env = (current.env - 0.018).coerceAtLeast(0.0)
                            if (current.env <= 0.001) {
                                voices.remove(entry.key, current)
                                continue
                            }
                        }
                        val p = current.phase
                        val sample = when {
                            isBass -> sin(p) * 0.85 + sin(p * 2.0) * 0.15
                            isEp -> sin(p) * 0.7 + sin(p * 2.0) * 0.22 * brightness + sin(p * 3.0) * 0.08
                            isPad -> sin(p) * 0.55 + sin(p * 1.005) * 0.35 + sin(p * 0.5) * 0.2
                            else -> sin(p) * 0.65 + sin(p * 2.0) * (0.25 * brightness) + sin(p * 3.0) * (0.10 * brightness)
                        }
                        val partVolume = slotVolumes[current.slotIndex] ?: 1f
                        val expression = slotExpressions[current.slotIndex] ?: 1f
                        mix += sample * current.env * current.velocity * partVolume * expression
                        current.phase += twoPi * current.freq * bendRatio / sampleRate
                        if (current.phase >= twoPi * 64.0) current.phase -= twoPi * 64.0
                    }
                    val scaled = (mix * masterGain * 0.45 * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buf[i] = scaled.toShort()
                }
                if (audioTrack.write(buf, 0, buf.size) < 0) break
            }
            running.set(false)
        }, "KeysHbtAudioThread").apply {
            isDaemon = true
            start()
        }
    }

    fun noteOn(midiNote: Int, velocity: Float = 0.85f) = noteOn(0, midiNote, velocity)

    fun noteOn(slotIndex: Int, midiNote: Int, velocity: Float = 0.85f) {
        if (slotIndex !in 0..7 || midiNote !in 0..127) return
        start()
        if (!running.get()) return
        val freq = 440.0 * 2.0.pow((midiNote - 69) / 12.0)
        voices[voiceKey(slotIndex, midiNote)] = Voice(
            slotIndex = slotIndex,
            midiNote = midiNote,
            freq = freq,
            phase = 0.0,
            env = 0.08,
            releasing = false,
            pendingRelease = false,
            velocity = velocity.coerceIn(0.01f, 1f)
        )
    }

    fun noteOff(midiNote: Int) = noteOff(0, midiNote)

    fun noteOff(slotIndex: Int, midiNote: Int) {
        if (slotIndex !in 0..7 || midiNote !in 0..127) return
        voices[voiceKey(slotIndex, midiNote)]?.let { voice ->
            if (sustainEnabled) voice.pendingRelease = true else voice.releasing = true
        }
    }

    fun setSlotVolume(slotIndex: Int, volume: Float) {
        if (slotIndex in 0..7) slotVolumes[slotIndex] = volume.coerceIn(0f, 1.25f)
    }

    fun setSlotExpression(slotIndex: Int, expression: Float) {
        if (slotIndex in 0..7) slotExpressions[slotIndex] = expression.coerceIn(0f, 1f)
    }

    fun setSlotEnabled(slotIndex: Int, enabled: Boolean) {
        if (slotIndex in 0..7) slotEnabled[slotIndex] = enabled
    }

    fun setSlotSolo(slotIndex: Int, solo: Boolean) {
        if (slotIndex in 0..7) slotSolo[slotIndex] = solo
    }

    fun setPitchBend(normalized: Float) {
        pitchBendNormalized = normalized.coerceIn(-1f, 1f)
    }

    fun allNotesOff() {
        sustainEnabled = false
        voices.clear()
    }

    fun release() {
        running.set(false)
        voices.clear()
        runCatching { thread?.join(250) }
        thread = null
        runCatching {
            track?.stop()
            track?.release()
        }
        track = null
    }
}
