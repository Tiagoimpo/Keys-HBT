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
        val midiNote: Int,
        val freq: Double,
        var phase: Double = 0.0,
        var env: Double = 0.0,
        var releasing: Boolean = false,
        val velocity: Float = 0.85f
    )

    private val voices = ConcurrentHashMap<Int, Voice>()
    private val running = AtomicBoolean(false)
    @Volatile var masterGain: Float = 0.8f
    @Volatile var brightness: Float = 0.5f
    @Volatile var sustainEnabled: Boolean = false
    @Volatile var timbrePreset: String = "Piano"

    private var track: AudioTrack? = null
    private var thread: Thread? = null

    fun start() {
        if (running.getAndSet(true)) return
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)

        val audioTrack = AudioTrack.Builder()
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

        track = audioTrack
        audioTrack.play()

        thread = Thread({
            val buf = ShortArray(256)
            val twoPi = 2.0 * PI
            while (running.get()) {
                val active = voices.values.toList()
                if (active.isEmpty()) {
                    buf.fill(0)
                    audioTrack.write(buf, 0, buf.size)
                    continue
                }
                val preset = timbrePreset.lowercase()
                val isEp = "dx" in preset || "rhodes" in preset || "ep" in preset
                val isPad = "pad" in preset || "string" in preset || "choir" in preset
                val isBass = "bass" in preset || "baixo" in preset

                for (i in buf.indices) {
                    var mix = 0.0
                    val toRemove = mutableListOf<Int>()
                    for (v in active) {
                        val current = voices[v.midiNote] ?: continue
                        if (!current.releasing) {
                            current.env = (current.env + 0.02).coerceAtMost(1.0)
                        } else {
                            val step = if (sustainEnabled) 0.0008 else 0.018
                            current.env = (current.env - step).coerceAtLeast(0.0)
                            if (current.env <= 0.001) {
                                toRemove.add(v.midiNote)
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
                        mix += sample * current.env * current.velocity
                        current.phase += twoPi * current.freq / sampleRate
                        if (current.phase >= twoPi * 64.0) current.phase -= twoPi * 64.0
                    }
                    toRemove.forEach { voices.remove(it) }
                    val scaled = (mix * masterGain * 0.45 * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buf[i] = scaled.toShort()
                }
                audioTrack.write(buf, 0, buf.size)
            }
        }, "KeysHbtAudioThread").apply {
            isDaemon = true
            start()
        }
    }

    fun noteOn(midiNote: Int, velocity: Float = 0.85f) {
        start()
        val freq = 440.0 * 2.0.pow((midiNote - 69) / 12.0)
        voices[midiNote] = Voice(
            midiNote = midiNote,
            freq = freq,
            phase = 0.0,
            env = 0.08,
            releasing = false,
            velocity = velocity.coerceIn(0.1f, 1f)
        )
    }

    fun noteOff(midiNote: Int) {
        voices[midiNote]?.releasing = true
    }

    fun allNotesOff() {
        voices.clear()
    }

    fun release() {
        running.set(false)
        voices.clear()
        runCatching { thread?.join(150) }
        thread = null
        runCatching {
            track?.stop()
            track?.release()
        }
        track = null
    }
}
