#include "stage_engine.h"

extern "C" bool keyshbt_fluidsynth_probe();

#define TSF_IMPLEMENTATION
#include "tsf.h"

#include <algorithm>
#include <chrono>
#include <cmath>
#include <android/log.h>

#define LOG_TAG "KeysHBT_Engine"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {
constexpr float kPi = 3.14159265358979323846f;
constexpr float kTwoPi = 6.28318530717958647692f;

inline float fastTanh(float x) {
    if (x < -3.0f) return -1.0f;
    if (x > 3.0f) return 1.0f;
    float x2 = x * x;
    return x * (27.0f + x2) / (27.0f + 9.0f * x2);
}

inline float midiNoteToFreq(float note) {
    return 440.0f * std::pow(2.0f, (note - 69.0f) / 12.0f);
}
} // namespace

StageAudioEngine::StageAudioEngine()
    : reverbL_(kReverbBufSize, 0.0f),
      reverbR_(kReverbBufSize, 0.0f),
      chorusL_(kChorusBufSize, 0.0f),
      chorusR_(kChorusBufSize, 0.0f),
      scratchBuf_(4096 * 2, 0.0f) {
    const bool fluidSynthReady = keyshbt_fluidsynth_probe();
    LOGI("FluidSynth 2.6.4 runtime probe: %s", fluidSynthReady ? "ready" : "failed");
    for (int s = 0; s < kNumSlots; ++s) {
        slotConfigs_[s].volume.store(s == 0 ? 0.85f : 0.70f);
        slotConfigs_[s].enabled.store(s < 2);
    }
}

StageAudioEngine::~StageAudioEngine() {
    stopEngine();
    std::lock_guard<std::mutex> lock(sfMutex_);
    for (int s = 0; s < kNumSlots; ++s) {
        if (slots_[s].tsfHandle != nullptr) {
            tsf_close(static_cast<tsf*>(slots_[s].tsfHandle));
            slots_[s].tsfHandle = nullptr;
        }
    }
}

bool StageAudioEngine::openStreamInternal(bool exclusive, int preferredBufferFrames) {
    oboe::AudioStreamBuilder builder;
    builder.setDirection(oboe::Direction::Output);
    builder.setPerformanceMode(oboe::PerformanceMode::LowLatency);
    builder.setSharingMode(exclusive ? oboe::SharingMode::Exclusive : oboe::SharingMode::Shared);
    builder.setSampleRate(48000);
    builder.setSampleRateConversionQuality(oboe::SampleRateConversionQuality::Medium);
    builder.setChannelCount(2);
    builder.setFormat(oboe::AudioFormat::Float);
    builder.setFramesPerCallback(preferredBufferFrames);
    builder.setUsage(oboe::Usage::Game);
    builder.setContentType(oboe::ContentType::Music);
    builder.setCallback(this);

    std::shared_ptr<oboe::AudioStream> tempStream;
    oboe::Result result = builder.openStream(tempStream);
    if (result != oboe::Result::OK || !tempStream) {
        LOGW("openStream failed (exclusive=%d): %s", exclusive ? 1 : 0, oboe::convertToText(result));
        return false;
    }

    int actualRate = tempStream->getSampleRate();
    if (actualRate <= 0) actualRate = 48000;
    int actualFrames = tempStream->getFramesPerCallback();
    if (actualFrames <= 0) actualFrames = preferredBufferFrames;

    sampleRate_.store(actualRate, std::memory_order_release);
    bufferFrames_.store(actualFrames, std::memory_order_release);
    exclusiveMode_.store(tempStream->getSharingMode() == oboe::SharingMode::Exclusive, std::memory_order_release);

    std::lock_guard<std::mutex> sfLock(sfMutex_);
    for (int s = 0; s < kNumSlots; ++s) {
        if (slots_[s].tsfHandle != nullptr) {
            tsf_set_output(static_cast<tsf*>(slots_[s].tsfHandle), TSF_STEREO_INTERLEAVED, actualRate, 0.0f);
        }
    }

    result = tempStream->requestStart();
    if (result != oboe::Result::OK) {
        LOGE("requestStart failed: %s", oboe::convertToText(result));
        tempStream->close();
        return false;
    }

    stream_ = tempStream;
    streamRunning_.store(true, std::memory_order_release);
    LOGI("Audio engine started: rate=%d frames=%d exclusive=%d",
         actualRate, actualFrames, exclusiveMode_.load() ? 1 : 0);
    return true;
}

bool StageAudioEngine::startEngine(bool preferExclusive, int preferredBufferFrames) {
    std::lock_guard<std::mutex> lock(streamMutex_);
    if (streamRunning_.load(std::memory_order_acquire)) {
        return true;
    }

    int clampedFrames = std::clamp(preferredBufferFrames, 32, 1024);
    if (preferExclusive && openStreamInternal(true, clampedFrames)) {
        return true;
    }
    if (openStreamInternal(false, clampedFrames)) {
        return true;
    }
    return openStreamInternal(false, 256);
}

void StageAudioEngine::stopEngine() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    streamRunning_.store(false, std::memory_order_release);
    if (stream_) {
        stream_->requestStop();
        stream_->close();
        stream_.reset();
    }
}

bool StageAudioEngine::loadSoundFont(int slotIndex, const std::string& filePath, int presetIndex) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return false;

    tsf* loaded = tsf_load_filename(filePath.c_str());
    if (!loaded) {
        LOGE("Failed to load SF2: %s", filePath.c_str());
        return false;
    }

    int rate = sampleRate_.load(std::memory_order_acquire);
    if (rate <= 0) rate = 48000;
    tsf_set_output(loaded, TSF_STEREO_INTERLEAVED, rate, 0.0f);
    tsf_set_max_voices(loaded, 128);

    int presetCount = tsf_get_presetcount(loaded);
    int safePreset = presetCount > 0 ? std::clamp(presetIndex, 0, presetCount - 1) : 0;

    std::lock_guard<std::mutex> lock(sfMutex_);
    if (slots_[slotIndex].tsfHandle != nullptr) {
        tsf_close(static_cast<tsf*>(slots_[slotIndex].tsfHandle));
    }
    slots_[slotIndex].tsfHandle = loaded;
    slots_[slotIndex].loadedPath = filePath;
    slots_[slotIndex].currentPreset = safePreset;
    slotConfigs_[slotIndex].presetIndex.store(safePreset, std::memory_order_release);
    LOGI("Loaded SF2 into slot %d: %s (preset=%d/%d)", slotIndex, filePath.c_str(), safePreset, presetCount);
    return true;
}

int StageAudioEngine::getPresetCount(int slotIndex) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return 0;
    std::lock_guard<std::mutex> lock(sfMutex_);
    if (slots_[slotIndex].tsfHandle == nullptr) return 0;
    return tsf_get_presetcount(static_cast<tsf*>(slots_[slotIndex].tsfHandle));
}

std::string StageAudioEngine::getPresetName(int slotIndex, int presetIndex) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return "";
    std::lock_guard<std::mutex> lock(sfMutex_);
    if (slots_[slotIndex].tsfHandle == nullptr) return "";
    tsf* handle = static_cast<tsf*>(slots_[slotIndex].tsfHandle);
    int count = tsf_get_presetcount(handle);
    if (presetIndex < 0 || presetIndex >= count) return "";
    const char* name = tsf_get_presetname(handle, presetIndex);
    return name ? std::string(name) : "";
}

bool StageAudioEngine::selectPreset(int slotIndex, int presetIndex) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return false;
    std::lock_guard<std::mutex> lock(sfMutex_);
    if (slots_[slotIndex].tsfHandle == nullptr) {
        slotConfigs_[slotIndex].presetIndex.store(std::max(0, presetIndex), std::memory_order_release);
        return true;
    }
    tsf* handle = static_cast<tsf*>(slots_[slotIndex].tsfHandle);
    int count = tsf_get_presetcount(handle);
    if (count <= 0) return false;
    int safeIdx = std::clamp(presetIndex, 0, count - 1);
    if (slots_[slotIndex].currentPreset == safeIdx && slots_[slotIndex].presetXfadePhase == 0) {
        return true;
    }
    if (slots_[slotIndex].noteCount <= 0 && slots_[slotIndex].presetXfadePhase == 0) {
        slots_[slotIndex].currentPreset = safeIdx;
        slots_[slotIndex].pendingPreset = -1;
        slots_[slotIndex].presetXfadeGain = 1.0f;
    } else {
        slots_[slotIndex].pendingPreset = safeIdx;
        slots_[slotIndex].presetXfadePhase = 1;
    }
    slotConfigs_[slotIndex].presetIndex.store(safeIdx, std::memory_order_release);
    return true;
}

int StageAudioEngine::applyVelocityCurve(int rawVel, int curve) const {
    int v = std::clamp(rawVel, 1, 127);
    float norm = static_cast<float>(v) / 127.0f;
    switch (curve) {
        case 0: // Soft
            norm = std::sqrt(norm);
            break;
        case 2: // Hard
            norm = norm * norm;
            break;
        case 3: // Fixed 100
            return 100;
        case 1: // Linear
        default:
            break;
    }
    return std::clamp(static_cast<int>(std::round(norm * 127.0f)), 1, 127);
}

void StageAudioEngine::noteOn(int slotIndex, int note, int velocity) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    if (velocity <= 0) {
        noteOff(slotIndex, note);
        return;
    }

    const auto& cfg = slotConfigs_[slotIndex];
    if (!cfg.enabled.load(std::memory_order_acquire)) return;

    int minN = cfg.minNote.load(std::memory_order_acquire);
    int maxN = cfg.maxNote.load(std::memory_order_acquire);
    if (note < minN || note > maxN) return;

    int transposedNote = std::clamp(note + cfg.transposeSemitones.load(std::memory_order_acquire), 0, 127);
    int curvedVel = applyVelocityCurve(velocity, cfg.velocityCurve.load(std::memory_order_acquire));
    float velFloat = static_cast<float>(curvedVel) / 127.0f;

    std::lock_guard<std::mutex> lock(sfMutex_);
    if (sustainedNotes_[slotIndex][transposedNote]) {
        sustainedNotes_[slotIndex][transposedNote] = false;
        if (slots_[slotIndex].tsfHandle != nullptr) {
            tsf_note_off(static_cast<tsf*>(slots_[slotIndex].tsfHandle), slots_[slotIndex].currentPreset, transposedNote);
        }
    }
    if (slots_[slotIndex].tsfHandle != nullptr) {
        tsf* handle = static_cast<tsf*>(slots_[slotIndex].tsfHandle);
        tsf_note_on(handle, slots_[slotIndex].currentPreset, transposedNote, velFloat);
        slots_[slotIndex].noteCount++;
        return;
    }

    // Fallback voice allocation when no SF2 is loaded yet
    auto& voices = fallbackVoices_[slotIndex];
    int freeIdx = -1;
    for (int i = 0; i < 16; ++i) {
        if (!voices[i].active) {
            freeIdx = i;
            break;
        }
    }
    if (freeIdx < 0) {
        freeIdx = 0;
    }
    voices[freeIdx].active = true;
    voices[freeIdx].note = transposedNote;
    voices[freeIdx].phase = 0.0f;
    voices[freeIdx].env = 1.0f;
    voices[freeIdx].velGain = 0.08f + 0.25f * velFloat;
}

void StageAudioEngine::noteOff(int slotIndex, int note) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    int transposedNote = std::clamp(note + slotConfigs_[slotIndex].transposeSemitones.load(std::memory_order_acquire), 0, 127);

    std::lock_guard<std::mutex> lock(sfMutex_);
    if (sustainDown_.load(std::memory_order_acquire)) {
        sustainedNotes_[slotIndex][transposedNote] = true;
        return;
    }

    if (slots_[slotIndex].tsfHandle != nullptr) {
        tsf* handle = static_cast<tsf*>(slots_[slotIndex].tsfHandle);
        tsf_note_off(handle, slots_[slotIndex].currentPreset, transposedNote);
        slots_[slotIndex].noteCount = std::max(0, slots_[slotIndex].noteCount - 1);
        return;
    }

    for (auto& v : fallbackVoices_[slotIndex]) {
        if (v.active && v.note == transposedNote) {
            v.active = false;
        }
    }
}

void StageAudioEngine::allNotesOff() {
    sustainDown_.store(false, std::memory_order_release);
    std::lock_guard<std::mutex> lock(sfMutex_);
    for (int s = 0; s < kNumSlots; ++s) {
        sustainedNotes_[s].fill(false);
        slots_[s].noteCount = 0;
        if (slots_[s].tsfHandle != nullptr) {
            tsf_note_off_all(static_cast<tsf*>(slots_[s].tsfHandle));
        }
        for (auto& v : fallbackVoices_[s]) {
            v.active = false;
            v.env = 0.0f;
        }
    }
}

void StageAudioEngine::setSustain(bool down) {
    bool wasDown = sustainDown_.exchange(down, std::memory_order_acq_rel);
    if (wasDown && !down) {
        std::lock_guard<std::mutex> lock(sfMutex_);
        for (int s = 0; s < kNumSlots; ++s) {
            for (int n = 0; n < 128; ++n) {
                if (sustainedNotes_[s][n]) {
                    sustainedNotes_[s][n] = false;
                    if (slots_[s].tsfHandle != nullptr) {
                        tsf_note_off(static_cast<tsf*>(slots_[s].tsfHandle), slots_[s].currentPreset, n);
                        slots_[s].noteCount = std::max(0, slots_[s].noteCount - 1);
                    }
                    for (auto& v : fallbackVoices_[s]) {
                        if (v.active && v.note == n) {
                            v.active = false;
                        }
                    }
                }
            }
        }
    }
}

void StageAudioEngine::setPitchBend(float normValue) {
    float clamped = std::clamp(normValue, -1.0f, 1.0f);
    pitchBend_.store(clamped, std::memory_order_release);
}

void StageAudioEngine::setSlotEnabled(int slotIndex, bool enabled) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    slotConfigs_[slotIndex].enabled.store(enabled, std::memory_order_release);
}

void StageAudioEngine::setSlotSolo(int slotIndex, bool solo) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    slotConfigs_[slotIndex].solo.store(solo, std::memory_order_release);
}

void StageAudioEngine::setSlotVolume(int slotIndex, float volume) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    slotConfigs_[slotIndex].volume.store(std::clamp(volume, 0.0f, 1.25f), std::memory_order_release);
}

void StageAudioEngine::setSlotPan(int slotIndex, float pan) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    slotConfigs_[slotIndex].pan.store(std::clamp(pan, -1.0f, 1.0f), std::memory_order_release);
}

void StageAudioEngine::setSlotTranspose(int slotIndex, int semitones) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    slotConfigs_[slotIndex].transposeSemitones.store(std::clamp(semitones, -36, 36), std::memory_order_release);
}

void StageAudioEngine::setSlotKeyRange(int slotIndex, int minNote, int maxNote) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    int lo = std::clamp(minNote, 0, 127);
    int hi = std::clamp(maxNote, 0, 127);
    if (lo > hi) std::swap(lo, hi);
    slotConfigs_[slotIndex].minNote.store(lo, std::memory_order_release);
    slotConfigs_[slotIndex].maxNote.store(hi, std::memory_order_release);
}

void StageAudioEngine::setSlotVelocityCurve(int slotIndex, int curve) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    slotConfigs_[slotIndex].velocityCurve.store(std::clamp(curve, 0, 3), std::memory_order_release);
}

void StageAudioEngine::setSlotParams(
    int slotIndex,
    float cutoff,
    float resonance,
    float attack,
    float release,
    float reverbSend,
    float chorusSend,
    float eqLow,
    float eqHigh
) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    auto& cfg = slotConfigs_[slotIndex];
    cfg.cutoff.store(std::clamp(cutoff, 0.05f, 1.0f), std::memory_order_release);
    cfg.resonance.store(std::clamp(resonance, 0.0f, 1.0f), std::memory_order_release);
    cfg.attack.store(std::clamp(attack, 0.0f, 1.0f), std::memory_order_release);
    cfg.release.store(std::clamp(release, 0.0f, 1.0f), std::memory_order_release);
    cfg.reverbSend.store(std::clamp(reverbSend, 0.0f, 1.0f), std::memory_order_release);
    cfg.chorusSend.store(std::clamp(chorusSend, 0.0f, 1.0f), std::memory_order_release);
    cfg.eqLow.store(std::clamp(eqLow, -12.0f, 12.0f), std::memory_order_release);
    cfg.eqHigh.store(std::clamp(eqHigh, -12.0f, 12.0f), std::memory_order_release);
}

void StageAudioEngine::setMasterVolume(float volume) {
    masterVolume_.store(std::clamp(volume, 0.0f, 1.25f), std::memory_order_release);
}

void StageAudioEngine::setLimiterEnabled(bool enabled) {
    limiterEnabled_.store(enabled, std::memory_order_release);
}

void StageAudioEngine::setReverbAmount(float amount) {
    reverbAmount_.store(std::clamp(amount, 0.0f, 1.0f), std::memory_order_release);
}

void StageAudioEngine::setChorusAmount(float amount) {
    chorusAmount_.store(std::clamp(amount, 0.0f, 1.0f), std::memory_order_release);
}

void StageAudioEngine::setMasterEq(float lowDb, float highDb) {
    masterEqLow_.store(std::clamp(lowDb, -12.0f, 12.0f), std::memory_order_release);
    masterEqHigh_.store(std::clamp(highDb, -12.0f, 12.0f), std::memory_order_release);
}

float StageAudioEngine::getEstimatedLatencyMs() const {
    int rate = sampleRate_.load(std::memory_order_acquire);
    int frames = bufferFrames_.load(std::memory_order_acquire);
    if (rate <= 0) rate = 48000;
    return (static_cast<float>(frames * 2) / static_cast<float>(rate)) * 1000.0f;
}

void StageAudioEngine::renderSynthFallback(int slotIndex, float* outStereo, int numFrames) {
    float sr = static_cast<float>(sampleRate_.load(std::memory_order_acquire));
    if (sr <= 0.0f) sr = 48000.0f;
    float bendSemis = pitchBend_.load(std::memory_order_acquire) * 2.0f;

    auto& voices = fallbackVoices_[slotIndex];
    for (int i = 0; i < numFrames; ++i) {
        float mix = 0.0f;
        for (auto& v : voices) {
            if (!v.active) continue;
            float freq = midiNoteToFreq(static_cast<float>(v.note) + bendSemis);
            float inc = freq / sr;
            // Warm polyphonic triangle + soft harmonic blend for live monitoring
            float tri = 2.0f * std::abs(2.0f * (v.phase - std::floor(v.phase + 0.5f))) - 1.0f;
            float sine = std::sin(kTwoPi * v.phase);
            mix += (0.55f * tri + 0.45f * sine) * v.velGain * v.env;
            v.phase += inc;
            if (v.phase >= 1.0f) v.phase -= 1.0f;
            if (!sustainDown_.load(std::memory_order_relaxed)) {
                v.env *= 0.99992f;
                if (v.env < 0.0005f) v.active = false;
            }
        }
        float softSample = fastTanh(mix);
        outStereo[i * 2] = softSample;
        outStereo[i * 2 + 1] = softSample;
    }
}

void StageAudioEngine::applySlotDsp(int slotIndex, float* stereoBuf, int numFrames) {
    const auto& cfg = slotConfigs_[slotIndex];
    float vol = cfg.volume.load(std::memory_order_acquire);
    float pan = cfg.pan.load(std::memory_order_acquire);
    float cutoff = cfg.cutoff.load(std::memory_order_acquire);
    float eqLowDb = cfg.eqLow.load(std::memory_order_acquire);
    float eqHighDb = cfg.eqHigh.load(std::memory_order_acquire);
    float revSend = cfg.reverbSend.load(std::memory_order_acquire) * reverbAmount_.load(std::memory_order_acquire);
    float choSend = cfg.chorusSend.load(std::memory_order_acquire) * chorusAmount_.load(std::memory_order_acquire);

    float angle = (pan + 1.0f) * 0.25f * kPi;
    float gainL = std::cos(angle) * vol;
    float gainR = std::sin(angle) * vol;

    float alpha = std::clamp(0.02f + cutoff * cutoff * 0.92f, 0.02f, 0.98f);
    float lowGain = std::pow(10.0f, eqLowDb / 20.0f) - 1.0f;
    float highGain = std::pow(10.0f, eqHighDb / 20.0f) - 1.0f;

    auto& slot = slots_[slotIndex];
    float sr = static_cast<float>(sampleRate_.load(std::memory_order_acquire));
    if (sr <= 0.0f) sr = 48000.0f;

    for (int i = 0; i < numFrames; ++i) {
        float l = stereoBuf[i * 2];
        float r = stereoBuf[i * 2 + 1];

        slot.lpStateL += alpha * (l - slot.lpStateL);
        slot.lpStateR += alpha * (r - slot.lpStateR);
        l = slot.lpStateL;
        r = slot.lpStateR;

        slot.eqLowStateL += 0.015f * (l - slot.eqLowStateL);
        slot.eqLowStateR += 0.015f * (r - slot.eqLowStateR);
        l += slot.eqLowStateL * lowGain;
        r += slot.eqLowStateR * lowGain;

        float highL = l - slot.lpStateL;
        float highR = r - slot.lpStateR;
        l += highL * highGain;
        r += highR * highGain;


        float xfade = slot.presetXfadeGain;
        if (slot.presetXfadePhase == 1) {
            const float stepOut = 1.0f / (sr * 0.022f);
            xfade -= stepOut;
            if (xfade <= 0.0f) {
                xfade = 0.0f;
                if (slot.pendingPreset >= 0) {
                    slot.currentPreset = slot.pendingPreset;
                    slot.pendingPreset = -1;
                }
                slot.presetXfadePhase = 2;
            }
            slot.presetXfadeGain = xfade;
        } else if (slot.presetXfadePhase == 2) {
            const float stepIn = 1.0f / (sr * 0.028f);
            xfade += stepIn;
            if (xfade >= 1.0f) {
                xfade = 1.0f;
                slot.presetXfadePhase = 0;
            }
            slot.presetXfadeGain = xfade;
        }
        const float smoothXfade = xfade * xfade * (3.0f - 2.0f * xfade);
        float outL = l * gainL * smoothXfade;
        float outR = r * gainR * smoothXfade;
        stereoBuf[i * 2] = outL;
        stereoBuf[i * 2 + 1] = outR;

        if (revSend > 0.001f) {
            int rIdx = reverbIdx_;
            reverbL_[rIdx] = reverbL_[rIdx] * 0.68f + outL * revSend;
            reverbR_[rIdx] = reverbR_[rIdx] * 0.68f + outR * revSend;
            reverbIdx_ = (reverbIdx_ + 1) % kReverbBufSize;
        }

        if (choSend > 0.001f) {
            int cIdx = chorusIdx_;
            chorusL_[cIdx] = outL * choSend;
            chorusR_[cIdx] = outR * choSend;
            chorusIdx_ = (chorusIdx_ + 1) % kChorusBufSize;
        }
    }
    chorusPhase_ += (static_cast<float>(numFrames) * 0.65f) / sr;
    if (chorusPhase_ >= 1.0f) chorusPhase_ -= 1.0f;
}

void StageAudioEngine::applyMasterDsp(float* stereoBuf, int numFrames) {
    float masterVol = masterVolume_.load(std::memory_order_acquire);
    bool limiter = limiterEnabled_.load(std::memory_order_acquire);
    float lowGain = std::pow(10.0f, masterEqLow_.load(std::memory_order_acquire) / 20.0f) - 1.0f;
    float highGain = std::pow(10.0f, masterEqHigh_.load(std::memory_order_acquire) / 20.0f) - 1.0f;

    float maxL = 0.0f;
    float maxR = 0.0f;

    float sr = static_cast<float>(sampleRate_.load(std::memory_order_acquire));
    if (sr <= 0.0f) sr = 48000.0f;
    int delayOffset = static_cast<int>((0.5f + 0.5f * std::sin(kTwoPi * chorusPhase_)) * 700.0f) + 120;

    for (int i = 0; i < numFrames; ++i) {
        int revTap1 = (reverbIdx_ - 3100 + kReverbBufSize) % kReverbBufSize;
        int revTap2 = (reverbIdx_ - 7900 + kReverbBufSize) % kReverbBufSize;
        float revL = 0.55f * reverbL_[revTap1] + 0.45f * reverbR_[revTap2];
        float revR = 0.55f * reverbR_[revTap1] + 0.45f * reverbL_[revTap2];

        int choTap = (chorusIdx_ - delayOffset + kChorusBufSize) % kChorusBufSize;
        float choL = chorusL_[choTap] * 0.6f;
        float choR = chorusR_[choTap] * 0.6f;

        float l = stereoBuf[i * 2] + revL + choL;
        float r = stereoBuf[i * 2 + 1] + revR + choR;

        masterLpL_ += 0.02f * (l - masterLpL_);
        masterLpR_ += 0.02f * (r - masterLpR_);
        masterHpL_ += 0.35f * (l - masterHpL_);
        masterHpR_ += 0.35f * (r - masterHpR_);

        l += masterLpL_ * lowGain + (l - masterHpL_) * highGain;
        r += masterLpR_ * lowGain + (r - masterHpR_) * highGain;

        l *= masterVol;
        r *= masterVol;

        if (limiter) {
            l = fastTanh(l * 1.05f);
            r = fastTanh(r * 1.05f);
        }

        stereoBuf[i * 2] = l;
        stereoBuf[i * 2 + 1] = r;

        float absL = std::abs(l);
        float absR = std::abs(r);
        if (absL > maxL) maxL = absL;
        if (absR > maxR) maxR = absR;
    }

    float prevL = peakL_.load(std::memory_order_relaxed);
    float prevR = peakR_.load(std::memory_order_relaxed);
    peakL_.store(std::max(maxL, prevL * 0.86f), std::memory_order_relaxed);
    peakR_.store(std::max(maxR, prevR * 0.86f), std::memory_order_relaxed);
}

oboe::DataCallbackResult StageAudioEngine::onAudioReady(
    oboe::AudioStream* /*audioStream*/,
    void* audioData,
    int32_t numFrames
) {
    auto t0 = std::chrono::steady_clock::now();
    float* out = static_cast<float*>(audioData);
    if (!out || numFrames <= 0) {
        return oboe::DataCallbackResult::Continue;
    }

    int neededFloats = numFrames * 2;
    if (static_cast<int>(scratchBuf_.size()) < neededFloats) {
        scratchBuf_.resize(neededFloats, 0.0f);
    }

    std::fill(out, out + neededFloats, 0.0f);

    bool anySolo = false;
    for (int s = 0; s < kNumSlots; ++s) {
        if (slotConfigs_[s].solo.load(std::memory_order_acquire)) {
            anySolo = true;
            break;
        }
    }

    if (sfMutex_.try_lock()) {
        for (int s = 0; s < kNumSlots; ++s) {
            bool enabled = slotConfigs_[s].enabled.load(std::memory_order_acquire);
            bool solo = slotConfigs_[s].solo.load(std::memory_order_acquire);
            if (!enabled || (anySolo && !solo)) continue;

            std::fill(scratchBuf_.begin(), scratchBuf_.begin() + neededFloats, 0.0f);

            if (slots_[s].tsfHandle != nullptr) {
                tsf_render_float(
                    static_cast<tsf*>(slots_[s].tsfHandle),
                    scratchBuf_.data(),
                    numFrames,
                    0
                );
            } else {
                renderSynthFallback(s, scratchBuf_.data(), numFrames);
            }

            applySlotDsp(s, scratchBuf_.data(), numFrames);

            for (int i = 0; i < neededFloats; ++i) {
                out[i] += scratchBuf_[i];
            }
        }
        sfMutex_.unlock();
    }

    applyMasterDsp(out, numFrames);

    auto t1 = std::chrono::steady_clock::now();
    double elapsedUs = std::chrono::duration<double, std::micro>(t1 - t0).count();
    double budgetUs = (static_cast<double>(numFrames) / static_cast<double>(std::max(1, sampleRate_.load()))) * 1e6;
    float loadPct = static_cast<float>(std::clamp((elapsedUs / std::max(1.0, budgetUs)) * 100.0, 0.0, 100.0));
    float prevCpu = cpuLoad_.load(std::memory_order_relaxed);
    cpuLoad_.store(prevCpu * 0.85f + loadPct * 0.15f, std::memory_order_relaxed);

    return oboe::DataCallbackResult::Continue;
}

void StageAudioEngine::onErrorAfterClose(
    oboe::AudioStream* /*audioStream*/,
    oboe::Result error
) {
    LOGW("Oboe stream error after close: %s. Reopening in Shared mode.", oboe::convertToText(error));
    streamRunning_.store(false, std::memory_order_release);
    openStreamInternal(false, bufferFrames_.load(std::memory_order_acquire));
}
