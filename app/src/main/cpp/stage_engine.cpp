#include "stage_engine.h"

#include <algorithm>
#include <chrono>
#include <cmath>
#include <android/log.h>

#define LOG_TAG "KeysHBT_FluidSynth"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {
constexpr float kPi = 3.14159265358979323846f;
inline int midi7(float value) {
    return std::clamp(static_cast<int>(std::lround(value)), 0, 127);
}
}

StageAudioEngine::StageAudioEngine()
    : renderScratch_(kRenderChunkFrames * 2, 0.0f),
      outputScratch_(kRenderChunkFrames * 2, 0.0f) {
    fluidSettings_ = new_fluid_settings();
    if (fluidSettings_ == nullptr) {
        LOGE("FluidSynth settings allocation failed");
        return;
    }

    fluid_settings_setnum(fluidSettings_, "synth.sample-rate", 48000.0);
    fluid_settings_setnum(fluidSettings_, "synth.gain", 0.8);
    fluid_settings_setint(fluidSettings_, "synth.polyphony", 256);
    fluid_settings_setint(fluidSettings_, "synth.cpu-cores", 1);
    fluid_settings_setint(fluidSettings_, "synth.reverb.active", 1);
    fluid_settings_setint(fluidSettings_, "synth.chorus.active", 1);

    fluidSynth_ = new_fluid_synth(fluidSettings_);
    if (fluidSynth_ == nullptr) {
        LOGE("FluidSynth synthesizer allocation failed");
        delete_fluid_settings(fluidSettings_);
        fluidSettings_ = nullptr;
        return;
    }

    fluid_synth_set_gain(fluidSynth_, 0.8f);
    fluid_synth_set_polyphony(fluidSynth_, 256);
    fluid_synth_set_interp_method(fluidSynth_, -1, FLUID_INTERP_4THORDER);

    commandQueue_.reserve(256);
    commandBuffer_.reserve(256);
    lastVolumeCc_.fill(-1);
    lastPanCc_.fill(-1);
    for (int s = 0; s < kNumSlots; ++s) {
        slotConfigVersions_[s].store(1, std::memory_order_relaxed);
        slotConfigs_[s].volume.store(s == 0 ? 0.85f : 0.70f);
        slotConfigs_[s].enabled.store(true);
        fluid_synth_cc(fluidSynth_, s, 7, midi7(slotConfigs_[s].volume.load() * 127.0f));
        fluid_synth_cc(fluidSynth_, s, 10, 64);
        fluid_synth_cc(fluidSynth_, s, 91, midi7(reverbAmount_.load() * 127.0f));
        fluid_synth_cc(fluidSynth_, s, 93, midi7(chorusAmount_.load() * 127.0f));
    }

    LOGI("FluidSynth engine initialized: sampleRate=48000 polyphony=256 channels=%d", kNumSlots);
    recoveryThread_ = std::thread(&StageAudioEngine::recoveryLoop, this);
}

StageAudioEngine::~StageAudioEngine() {
    shuttingDown_.store(true, std::memory_order_release);
    stopEngine();
    {
        std::lock_guard<std::mutex> lock(recoveryMutex_);
        recoveryStop_ = true;
        recoveryPending_ = false;
    }
    recoveryCv_.notify_all();
    if (recoveryThread_.joinable()) recoveryThread_.join();
    std::lock_guard<std::mutex> lock(synthMutex_);
    if (fluidSynth_ != nullptr) {
        delete_fluid_synth(fluidSynth_);
        fluidSynth_ = nullptr;
    }
    if (fluidSettings_ != nullptr) {
        delete_fluid_settings(fluidSettings_);
        fluidSettings_ = nullptr;
    }
}

bool StageAudioEngine::rebuildSynthAtSampleRate(int sampleRate) {
    if (sampleRate < 8000 || sampleRate > 96000) return false;
    std::lock_guard<std::mutex> lock(synthMutex_);
    if (fluidSynth_ == nullptr || fluidSettings_ == nullptr) return false;
    if (sampleRate == synthSampleRate_) return true;
    fluid_settings_t* newSettings = new_fluid_settings();
    if (newSettings == nullptr) return false;

    fluid_settings_setnum(newSettings, "synth.sample-rate", static_cast<double>(sampleRate));
    fluid_settings_setnum(newSettings, "synth.gain", 0.8);
    fluid_settings_setint(newSettings, "synth.polyphony", 256);
    fluid_settings_setint(newSettings, "synth.cpu-cores", 1);
    fluid_settings_setint(newSettings, "synth.reverb.active", 1);
    fluid_settings_setint(newSettings, "synth.chorus.active", 1);

    fluid_synth_t* newSynth = new_fluid_synth(newSettings);
    if (newSynth == nullptr) {
        delete_fluid_settings(newSettings);
        return false;
    }
    fluid_synth_set_gain(newSynth, 0.8f);
    fluid_synth_set_polyphony(newSynth, 256);
    fluid_synth_set_interp_method(newSynth, -1, FLUID_INTERP_4THORDER);

    const auto previousSlots = slots_;
    fluid_synth_t* oldSynth = fluidSynth_;
    fluid_settings_t* oldSettings = fluidSettings_;
    fluidSynth_ = newSynth;
    fluidSettings_ = newSettings;
    delete_fluid_synth(oldSynth);
    delete_fluid_settings(oldSettings);

    std::unordered_map<std::string, int> newSoundFontIds;
    std::array<SlotRuntime, kNumSlots> newSlots;
    const int bend = std::clamp(
        static_cast<int>(std::lround((pitchBend_.load(std::memory_order_acquire) + 1.0f) * 8191.5f)),
        0, 16383);

    for (int slotIndex = 0; slotIndex < kNumSlots; ++slotIndex) {
        const auto& oldSlot = previousSlots[slotIndex];
        if (oldSlot.loadedPath.empty()) continue;

        int soundFontId = -1;
        auto known = newSoundFontIds.find(oldSlot.loadedPath);
        if (known != newSoundFontIds.end()) {
            soundFontId = known->second;
        } else {
            soundFontId = fluid_synth_sfload(newSynth, oldSlot.loadedPath.c_str(), 0);
            if (soundFontId == FLUID_FAILED) {
                LOGW("Could not restore SoundFont at %d Hz: %s", sampleRate, oldSlot.loadedPath.c_str());
                continue;
            }
        }

        fluid_sfont_t* soundFont = fluid_synth_get_sfont_by_id(newSynth, soundFontId);
        if (soundFont == nullptr) {
            LOGW("SoundFont unavailable while rebuilding sample rate: %s", oldSlot.loadedPath.c_str());
            if (known == newSoundFontIds.end()) fluid_synth_sfunload(newSynth, soundFontId, 0);
            continue;
        }

        std::vector<PresetInfo> presets;
        fluid_sfont_iteration_start(soundFont);
        fluid_preset_t* preset = nullptr;
        while ((preset = fluid_sfont_iteration_next(soundFont)) != nullptr) {
            PresetInfo info;
            info.bank = fluid_preset_get_banknum(preset);
            info.program = fluid_preset_get_num(preset);
            const char* name = fluid_preset_get_name(preset);
            info.name = name ? name : "Unnamed preset";
            presets.push_back(std::move(info));
        }
        if (presets.empty()) {
            LOGW("SoundFont has no presets after sample-rate rebuild: %s", oldSlot.loadedPath.c_str());
            if (known == newSoundFontIds.end()) fluid_synth_sfunload(newSynth, soundFontId, 0);
            continue;
        }

        const int safePreset = std::clamp(oldSlot.currentPreset, 0, static_cast<int>(presets.size()) - 1);
        const auto& selected = presets[safePreset];
        if (fluid_synth_program_select(newSynth, slotIndex, soundFontId,
                                       selected.bank, selected.program) != FLUID_OK) {
            LOGW("Could not restore preset %d for slot %d", safePreset, slotIndex);
            if (known == newSoundFontIds.end()) fluid_synth_sfunload(newSynth, soundFontId, 0);
            continue;
        }

        newSoundFontIds[oldSlot.loadedPath] = soundFontId;
        newSlots[slotIndex].soundFontId = soundFontId;
        newSlots[slotIndex].loadedPath = oldSlot.loadedPath;
        newSlots[slotIndex].presets = std::move(presets);
        newSlots[slotIndex].currentPreset = safePreset;
        newSlots[slotIndex].noteCount = 0;

        const auto& config = slotConfigs_[slotIndex];
        fluid_synth_set_gen(newSynth, slotIndex, GEN_FILTERFC,
            -11000.0f + config.cutoff.load(std::memory_order_acquire) * 11000.0f);
        fluid_synth_set_gen(newSynth, slotIndex, GEN_FILTERQ,
            config.resonance.load(std::memory_order_acquire) * 960.0f);
        fluid_synth_set_gen(newSynth, slotIndex, GEN_VOLENVATTACK,
            config.attack.load(std::memory_order_acquire) * 2400.0f);
        fluid_synth_set_gen(newSynth, slotIndex, GEN_VOLENVRELEASE,
            config.release.load(std::memory_order_acquire) * 2400.0f);
        fluid_synth_cc(newSynth, slotIndex, 7,
            midi7(config.volume.load(std::memory_order_acquire) * 127.0f));
        fluid_synth_cc(newSynth, slotIndex, 10,
            midi7((config.pan.load(std::memory_order_acquire) + 1.0f) * 63.5f));
        fluid_synth_cc(newSynth, slotIndex, 11,
            midi7(config.expression.load(std::memory_order_acquire) * 127.0f));
        fluid_synth_cc(newSynth, slotIndex, 91,
            midi7(config.reverbSend.load(std::memory_order_acquire) * reverbAmount_.load() * 127.0f));
        fluid_synth_cc(newSynth, slotIndex, 93,
            midi7(config.chorusSend.load(std::memory_order_acquire) * chorusAmount_.load() * 127.0f));
        fluid_synth_cc(newSynth, slotIndex, 64, sustainDown_.load() ? 127 : 0);
        fluid_synth_pitch_bend(newSynth, slotIndex, bend);
    }

    slots_ = std::move(newSlots);
    soundFontIds_ = std::move(newSoundFontIds);
    synthSampleRate_ = sampleRate;
    for (auto& slotCounts : activeNoteCounts_) slotCounts.fill(0);
    LOGI("FluidSynth rebuilt at negotiated output rate: %d Hz", sampleRate);
    return true;
}

bool StageAudioEngine::openStreamInternal(bool exclusive, int preferredBufferFrames) {
    if (fluidSynth_ == nullptr) {
        lastAudioError_ += "Motor FluidSynth não foi inicializado. ";
        return false;
    }

    // Android devices/drivers differ in supported output formats and performance
    // modes. Try a small compatibility matrix instead of assuming FLOAT + LowLatency.
    // The callback already converts both FLOAT and I16 and supports mono/stereo output.
    const int requestedDeviceId = preferredDeviceId_.load(std::memory_order_acquire);
    const oboe::AudioFormat formats[] = {
        oboe::AudioFormat::Float,
        oboe::AudioFormat::I16
    };
    const oboe::PerformanceMode performanceModes[] = {
        oboe::PerformanceMode::LowLatency,
        oboe::PerformanceMode::None
    };

    std::shared_ptr<oboe::AudioStream> tempStream;
    oboe::Result result = oboe::Result::OK;
    std::string attempts;
    for (const auto format : formats) {
        for (const auto performanceMode : performanceModes) {
            oboe::AudioStreamBuilder builder;
            builder.setDirection(oboe::Direction::Output);
            builder.setPerformanceMode(performanceMode);
            builder.setSharingMode(exclusive ? oboe::SharingMode::Exclusive : oboe::SharingMode::Shared);
            builder.setFormat(format);
            builder.setUsage(oboe::Usage::Media);
            builder.setContentType(oboe::ContentType::Music);
            if (requestedDeviceId >= 0) builder.setDeviceId(requestedDeviceId);
            // Leave sample rate, channel count and callback size to Android.
            builder.setCallback(this);

            result = builder.openStream(tempStream);
            if (result == oboe::Result::OK && tempStream) {
                LOGI("Oboe stream opened: format=%s performance=%s sharing=%s",
                     format == oboe::AudioFormat::Float ? "FLOAT" : "I16",
                     performanceMode == oboe::PerformanceMode::LowLatency ? "LOW_LATENCY" : "NONE",
                     exclusive ? "EXCLUSIVE" : "SHARED");
                break;
            }

            const std::string attempt = std::string(format == oboe::AudioFormat::Float ? "FLOAT" : "I16") +
                "/" + (performanceMode == oboe::PerformanceMode::LowLatency ? "LOW_LATENCY" : "NONE") +
                ": " + oboe::convertToText(result);
            if (!attempts.empty()) attempts += "; ";
            attempts += attempt;
            if (tempStream) {
                tempStream->close();
                tempStream.reset();
            }
        }
        if (tempStream) break;
    }

    // Last-resort path: let Android choose the output format, channel count,
    // sample rate, usage and device. This avoids rejecting a valid device because
    // one of the optional stream hints is unsupported by its audio HAL.
    if (!tempStream) {
        oboe::AudioStreamBuilder fallbackBuilder;
        fallbackBuilder.setDirection(oboe::Direction::Output);
        fallbackBuilder.setSharingMode(oboe::SharingMode::Shared);
        fallbackBuilder.setPerformanceMode(oboe::PerformanceMode::None);
        fallbackBuilder.setCallback(this);
        result = fallbackBuilder.openStream(tempStream);

        if (result == oboe::Result::OK && tempStream) {
            const auto negotiatedFormat = tempStream->getFormat();
            const int negotiatedChannels = tempStream->getChannelCount();
            const bool supportedFormat =
                negotiatedFormat == oboe::AudioFormat::Float ||
                negotiatedFormat == oboe::AudioFormat::I16;
            if (!supportedFormat || negotiatedChannels < 1) {
                LOGW("Oboe default fallback negotiated unsupported output: format=%d channels=%d",
                     static_cast<int>(negotiatedFormat), negotiatedChannels);
                tempStream->close();
                tempStream.reset();
                attempts += (attempts.empty() ? "" : "; ");
                attempts += "DEFAULT_SHARED: formato/canais negociados não suportados";
            } else {
                LOGI("Oboe default fallback opened: format=%d channels=%d rate=%d device=%d",
                     static_cast<int>(negotiatedFormat), negotiatedChannels,
                     tempStream->getSampleRate(), tempStream->getDeviceId());
            }
        } else {
            attempts += (attempts.empty() ? "" : "; ");
            attempts += std::string("DEFAULT_SHARED: ") + oboe::convertToText(result);
            if (tempStream) {
                tempStream->close();
                tempStream.reset();
            }
        }
    }

    // Final compatibility backend: some Android audio HALs reject AAudio
    // stream configurations even when all optional hints are omitted. Force
    // OpenSL ES with a conservative, widely supported PCM16 stereo format.
    if (!tempStream) {
        oboe::AudioStreamBuilder openSlBuilder;
        openSlBuilder.setAudioApi(oboe::AudioApi::OpenSLES);
        openSlBuilder.setDirection(oboe::Direction::Output);
        openSlBuilder.setSharingMode(oboe::SharingMode::Shared);
        openSlBuilder.setPerformanceMode(oboe::PerformanceMode::None);
        openSlBuilder.setFormat(oboe::AudioFormat::I16);
        openSlBuilder.setChannelCount(2);
        openSlBuilder.setSampleRate(44100);
        openSlBuilder.setUsage(oboe::Usage::Media);
        openSlBuilder.setContentType(oboe::ContentType::Music);
        openSlBuilder.setCallback(this);
        result = openSlBuilder.openStream(tempStream);

        if (result == oboe::Result::OK && tempStream) {
            LOGI("Oboe OpenSL ES fallback opened: format=I16 channels=%d rate=%d",
                 tempStream->getChannelCount(), tempStream->getSampleRate());
        } else {
            attempts += (attempts.empty() ? "" : "; ");
            attempts += std::string("OPENSL_ES_I16_44100: ") + oboe::convertToText(result);
            if (tempStream) {
                tempStream->close();
                tempStream.reset();
            }
        }
    }

    if (result != oboe::Result::OK || !tempStream) {
        const std::string reason = std::string("openStream ") +
            (exclusive ? "exclusivo" : "compartilhado") + ": " +
            (attempts.empty() ? oboe::convertToText(result) : attempts);
        LOGW("Oboe %s", reason.c_str());
        if (!lastAudioError_.empty()) lastAudioError_ += " | ";
        lastAudioError_ += reason;
        return false;
    }

    // Apply the user's requested stream buffer after the device has negotiated
    // its burst size. Oboe may clamp this to a supported value.
    const int requestedBuffer = std::clamp(preferredBufferFrames, 32, 2048);
    (void) tempStream->setBufferSizeInFrames(requestedBuffer);

    int actualRate = tempStream->getSampleRate();
    if (actualRate <= 0) actualRate = 48000;
    int actualFrames = tempStream->getBufferSizeInFrames();
    if (actualFrames <= 0) actualFrames = tempStream->getFramesPerCallback();
    if (actualFrames <= 0) actualFrames = std::max(1, requestedBuffer);

    if (actualRate != synthSampleRate_ && !rebuildSynthAtSampleRate(actualRate)) {
        const std::string reason = "Não foi possível alinhar o FluidSynth à taxa de saída " +
            std::to_string(actualRate) + " Hz.";
        LOGE("%s", reason.c_str());
        if (!lastAudioError_.empty()) lastAudioError_ += " | ";
        lastAudioError_ += reason;
        tempStream->close();
        return false;
    }

    sampleRate_.store(actualRate, std::memory_order_release);
    bufferFrames_.store(actualFrames, std::memory_order_release);
    exclusiveMode_.store(tempStream->getSharingMode() == oboe::SharingMode::Exclusive,
                         std::memory_order_release);

    result = tempStream->requestStart();
    if (result != oboe::Result::OK) {
        const std::string reason = std::string("requestStart: ") + oboe::convertToText(result);
        LOGE("Oboe %s", reason.c_str());
        if (!lastAudioError_.empty()) lastAudioError_ += " | ";
        lastAudioError_ += reason;
        tempStream->close();
        return false;
    }

    stream_ = tempStream;
    streamRunning_.store(true, std::memory_order_release);
    LOGI("Audio output started: rate=%d frames=%d exclusive=%d",
         actualRate, actualFrames, exclusiveMode_.load() ? 1 : 0);
    return true;
}

bool StageAudioEngine::startEngine(bool preferExclusive, int preferredBufferFrames) {
    streamGeneration_.fetch_add(1, std::memory_order_acq_rel);
    recoveryAllowed_.store(true, std::memory_order_release);
    std::lock_guard<std::mutex> lock(streamMutex_);
    if (streamRunning_.load(std::memory_order_acquire)) return true;
    lastAudioError_.clear();
    if (fluidSynth_ == nullptr) {
        recoveryAllowed_.store(false, std::memory_order_release);
        lastAudioError_ = "Motor FluidSynth não foi inicializado.";
        return false;
    }

    const int clampedFrames = std::clamp(preferredBufferFrames, 32, 1024);
    if (preferExclusive && openStreamInternal(true, clampedFrames)) return true;
    if (openStreamInternal(false, clampedFrames)) return true;
    if (preferredDeviceId_.exchange(-1, std::memory_order_acq_rel) >= 0) {
        LOGW("Preferred output device unavailable; falling back to system default");
        if (openStreamInternal(false, clampedFrames)) return true;
    }
    if (openStreamInternal(false, 256)) return true;
    if (lastAudioError_.empty()) lastAudioError_ = "Oboe não conseguiu abrir a saída de áudio.";
    LOGE("Audio output could not start after all fallback attempts: %s", lastAudioError_.c_str());
    return false;
}

void StageAudioEngine::setTestToneEnabled(bool enabled) {
    testToneEnabled_.store(enabled, std::memory_order_release);
}

std::string StageAudioEngine::getLastAudioError() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    return lastAudioError_.empty() ? "Sem detalhes adicionais do Oboe." : lastAudioError_;
}

void StageAudioEngine::stopEngine() {
    recoveryAllowed_.store(false, std::memory_order_release);
    streamGeneration_.fetch_add(1, std::memory_order_acq_rel);
    {
        std::lock_guard<std::mutex> recoveryLock(recoveryMutex_);
        recoveryPending_ = false;
    }
    std::lock_guard<std::mutex> lock(streamMutex_);
    streamRunning_.store(false, std::memory_order_release);
    if (stream_) {
        stream_->requestStop();
        stream_->close();
        stream_.reset();
    }
    {
        std::lock_guard<std::mutex> commandLock(commandMutex_);
        commandQueue_.clear();
    }
    if (fluidSynth_ != nullptr) {
        std::lock_guard<std::mutex> synthLock(synthMutex_);
        allNotesOffLocked();
    }
}

bool StageAudioEngine::loadSoundFont(int slotIndex, const std::string& filePath, int presetIndex) {
    if (slotIndex < 0 || slotIndex >= kNumSlots || filePath.empty()) return false;

    std::lock_guard<std::mutex> lock(synthMutex_);
    if (fluidSynth_ == nullptr) return false;
    int soundFontId = -1;
    bool newlyLoaded = false;
    auto existing = soundFontIds_.find(filePath);
    if (existing != soundFontIds_.end()) {
        soundFontId = existing->second;
    } else {
        soundFontId = fluid_synth_sfload(fluidSynth_, filePath.c_str(), 0);
        if (soundFontId == FLUID_FAILED) {
            LOGE("FluidSynth could not load SoundFont: %s", filePath.c_str());
            return false;
        }
        newlyLoaded = true;
    }
    auto rollbackNewSoundFont = [&]() {
        if (newlyLoaded && soundFontId >= 0) fluid_synth_sfunload(fluidSynth_, soundFontId, 0);
    };

    fluid_sfont_t* soundFont = fluid_synth_get_sfont_by_id(fluidSynth_, soundFontId);
    if (soundFont == nullptr) {
        LOGE("Loaded SoundFont ID %d cannot be queried", soundFontId);
        rollbackNewSoundFont();
        return false;
    }

    std::vector<PresetInfo> presets;
    fluid_sfont_iteration_start(soundFont);
    fluid_preset_t* preset = nullptr;
    while ((preset = fluid_sfont_iteration_next(soundFont)) != nullptr) {
        PresetInfo info;
        info.bank = fluid_preset_get_banknum(preset);
        info.program = fluid_preset_get_num(preset);
        const char* name = fluid_preset_get_name(preset);
        info.name = name ? name : "Unnamed preset";
        presets.push_back(std::move(info));
    }

    if (presets.empty()) {
        LOGE("SoundFont has no readable presets: %s", filePath.c_str());
        rollbackNewSoundFont();
        return false;
    }

    const int safePreset = std::clamp(presetIndex, 0, static_cast<int>(presets.size()) - 1);
    const PresetInfo& selected = presets[safePreset];
    if (fluid_synth_program_select(fluidSynth_, slotIndex, soundFontId,
                                   selected.bank, selected.program) != FLUID_OK) {
        LOGE("FluidSynth preset selection failed: slot=%d preset=%d", slotIndex, safePreset);
        rollbackNewSoundFont();
        return false;
    }

    const int oldSoundFontId = slots_[slotIndex].soundFontId;
    const std::string oldPath = slots_[slotIndex].loadedPath;
    if (newlyLoaded) soundFontIds_[filePath] = soundFontId;

    slots_[slotIndex].soundFontId = soundFontId;
    slots_[slotIndex].loadedPath = filePath;
    slots_[slotIndex].presets = std::move(presets);
    slots_[slotIndex].currentPreset = safePreset;
    slots_[slotIndex].noteCount = 0;
    activeNoteCounts_[slotIndex].fill(0);
    slotConfigs_[slotIndex].presetIndex.store(safePreset, std::memory_order_release);
    fluid_synth_all_sounds_off(fluidSynth_, slotIndex);
    applySlotGenerators(slotIndex);

    if (oldSoundFontId >= 0 && oldSoundFontId != soundFontId) {
        bool stillUsed = false;
        for (int s = 0; s < kNumSlots; ++s) {
            if (s != slotIndex && slots_[s].soundFontId == oldSoundFontId) {
                stillUsed = true;
                break;
            }
        }
        if (!stillUsed) {
            fluid_synth_sfunload(fluidSynth_, oldSoundFontId, 0);
            soundFontIds_.erase(oldPath);
        }
    }

    LOGI("FluidSynth loaded '%s' in channel %d with %zu presets",
         filePath.c_str(), slotIndex + 1, slots_[slotIndex].presets.size());
    return true;
}

int StageAudioEngine::getPresetCount(int slotIndex) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return 0;
    std::lock_guard<std::mutex> lock(synthMutex_);
    return static_cast<int>(slots_[slotIndex].presets.size());
}

std::string StageAudioEngine::getPresetName(int slotIndex, int presetIndex) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return "";
    std::lock_guard<std::mutex> lock(synthMutex_);
    const auto& presets = slots_[slotIndex].presets;
    if (presetIndex < 0 || presetIndex >= static_cast<int>(presets.size())) return "";
    return presets[presetIndex].name;
}

bool StageAudioEngine::selectPreset(int slotIndex, int presetIndex) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return false;
    std::lock_guard<std::mutex> lock(synthMutex_);
    auto& slot = slots_[slotIndex];
    if (slot.soundFontId < 0 || presetIndex < 0 ||
        presetIndex >= static_cast<int>(slot.presets.size())) {
        return false;
    }

    const PresetInfo& preset = slot.presets[presetIndex];
    if (fluid_synth_program_select(fluidSynth_, slotIndex, slot.soundFontId,
                                   preset.bank, preset.program) != FLUID_OK) {
        return false;
    }
    fluid_synth_all_sounds_off(fluidSynth_, slotIndex);
    activeNoteCounts_[slotIndex].fill(0);
    slot.currentPreset = presetIndex;
    slot.noteCount = 0;
    slotConfigs_[slotIndex].presetIndex.store(presetIndex, std::memory_order_release);
    applySlotGenerators(slotIndex);
    return true;
}

int StageAudioEngine::applyVelocityCurve(int rawVel, int curve) const {
    int velocity = std::clamp(rawVel, 1, 127);
    float norm = static_cast<float>(velocity) / 127.0f;
    switch (curve) {
        case 0: norm = std::sqrt(norm); break;
        case 2: norm *= norm; break;
        case 3: return 100;
        default: break;
    }
    return std::clamp(static_cast<int>(std::lround(norm * 127.0f)), 1, 127);
}

void StageAudioEngine::enqueueAudioCommand(const AudioCommand& command) {
    std::lock_guard<std::mutex> lock(commandMutex_);
    if (commandQueue_.size() >= 2048) {
        commandQueueOverflows_.fetch_add(1, std::memory_order_relaxed);
        commandQueue_.clear();
        commandQueue_.push_back(AudioCommand{AudioCommandType::AllNotesOff});
        return;
    }
    commandQueue_.push_back(command);
}

void StageAudioEngine::processAudioCommands() {
    commandBuffer_.clear();
    if (commandMutex_.try_lock()) {
        commandBuffer_.swap(commandQueue_);
        commandMutex_.unlock();
    }
    for (const auto& command : commandBuffer_) {
        switch (command.type) {
            case AudioCommandType::NoteOn:
                noteOnLocked(command.slotIndex, command.note, command.value);
                break;
            case AudioCommandType::NoteOff:
                noteOffLocked(command.slotIndex, command.note);
                break;
            case AudioCommandType::AllNotesOff:
                allNotesOffLocked();
                break;
            case AudioCommandType::Sustain: {
                const bool down = command.value != 0;
                sustainDown_.store(down, std::memory_order_release);
                for (int s = 0; s < kNumSlots; ++s) fluid_synth_cc(fluidSynth_, s, 64, down ? 127 : 0);
                break;
            }
            case AudioCommandType::PitchBend: {
                const float value = std::clamp(command.floatValue, -1.0f, 1.0f);
                pitchBend_.store(value, std::memory_order_release);
                const int bend = std::clamp(static_cast<int>(std::lround((value + 1.0f) * 8191.5f)), 0, 16383);
                for (int s = 0; s < kNumSlots; ++s) fluid_synth_pitch_bend(fluidSynth_, s, bend);
                break;
            }
        }
    }
    commandBuffer_.clear();
}

void StageAudioEngine::noteOnLocked(int slotIndex, int note, int velocity) {
    if (slotIndex < 0 || slotIndex >= kNumSlots || note < 0 || note > 127 ||
        velocity <= 0 || fluidSynth_ == nullptr) return;
    const auto& config = slotConfigs_[slotIndex];
    if (!config.enabled.load(std::memory_order_acquire)) return;
    const int minNote = config.minNote.load(std::memory_order_acquire);
    const int maxNote = config.maxNote.load(std::memory_order_acquire);
    if (note < minNote || note > maxNote || slots_[slotIndex].soundFontId < 0) return;
    const int transposed = std::clamp(
        note + config.transposeSemitones.load(std::memory_order_acquire), 0, 127);
    const int curvedVelocity = applyVelocityCurve(
        velocity, config.velocityCurve.load(std::memory_order_acquire));
    auto& activeCount = activeNoteCounts_[slotIndex][note];
    if (activeCount >= 16) return;
    if (fluid_synth_noteon(fluidSynth_, slotIndex, transposed, curvedVelocity) == FLUID_OK) {
        activeNoteMap_[slotIndex][note][activeCount] = transposed;
        ++activeCount;
        ++slots_[slotIndex].noteCount;
    }
}

void StageAudioEngine::noteOffLocked(int slotIndex, int note) {
    if (slotIndex < 0 || slotIndex >= kNumSlots || note < 0 || note > 127 ||
        fluidSynth_ == nullptr) return;
    auto& activeCount = activeNoteCounts_[slotIndex][note];
    if (activeCount == 0 || slots_[slotIndex].soundFontId < 0) return;
    --activeCount;
    const int transposed = activeNoteMap_[slotIndex][note][activeCount];
    fluid_synth_noteoff(fluidSynth_, slotIndex, transposed);
    slots_[slotIndex].noteCount = std::max(0, slots_[slotIndex].noteCount - 1);
}

void StageAudioEngine::allNotesOffLocked() {
    sustainDown_.store(false, std::memory_order_release);
    for (int s = 0; s < kNumSlots; ++s) {
        activeNoteCounts_[s].fill(0);
        slots_[s].noteCount = 0;
        if (fluidSynth_ != nullptr) {
            fluid_synth_all_sounds_off(fluidSynth_, s);
            fluid_synth_cc(fluidSynth_, s, 64, 0);
        }
    }
}

void StageAudioEngine::noteOn(int slotIndex, int note, int velocity) {
    if (slotIndex < 0 || slotIndex >= kNumSlots || note < 0 || note > 127 ||
        velocity <= 0) return;
    const AudioCommand command{AudioCommandType::NoteOn, slotIndex, note, velocity, 0.0f};
    if (streamRunning_.load(std::memory_order_acquire)) {
        enqueueAudioCommand(command);
    } else {
        std::lock_guard<std::mutex> lock(synthMutex_);
        noteOnLocked(slotIndex, note, velocity);
    }
}

void StageAudioEngine::noteOff(int slotIndex, int note) {
    if (slotIndex < 0 || slotIndex >= kNumSlots || note < 0 || note > 127) return;
    const AudioCommand command{AudioCommandType::NoteOff, slotIndex, note, 0, 0.0f};
    if (streamRunning_.load(std::memory_order_acquire)) {
        enqueueAudioCommand(command);
    } else {
        std::lock_guard<std::mutex> lock(synthMutex_);
        noteOffLocked(slotIndex, note);
    }
}

void StageAudioEngine::allNotesOff() {
    if (streamRunning_.load(std::memory_order_acquire)) {
        enqueueAudioCommand(AudioCommand{AudioCommandType::AllNotesOff});
    } else {
        std::lock_guard<std::mutex> lock(synthMutex_);
        allNotesOffLocked();
    }
}

void StageAudioEngine::setSustain(bool down) {
    const AudioCommand command{AudioCommandType::Sustain, 0, 0, down ? 1 : 0, 0.0f};
    if (streamRunning_.load(std::memory_order_acquire)) {
        enqueueAudioCommand(command);
    } else {
        std::lock_guard<std::mutex> lock(synthMutex_);
        if (fluidSynth_ == nullptr) return;
        sustainDown_.store(down, std::memory_order_release);
        for (int s = 0; s < kNumSlots; ++s) fluid_synth_cc(fluidSynth_, s, 64, down ? 127 : 0);
    }
}

void StageAudioEngine::setPitchBend(float normValue) {
    const float clamped = std::clamp(normValue, -1.0f, 1.0f);
    const AudioCommand command{AudioCommandType::PitchBend, 0, 0, 0, clamped};
    if (streamRunning_.load(std::memory_order_acquire)) {
        enqueueAudioCommand(command);
    } else {
        std::lock_guard<std::mutex> lock(synthMutex_);
        if (fluidSynth_ == nullptr) return;
        pitchBend_.store(clamped, std::memory_order_release);
        const int bend = std::clamp(static_cast<int>(std::lround((clamped + 1.0f) * 8191.5f)), 0, 16383);
        for (int s = 0; s < kNumSlots; ++s) fluid_synth_pitch_bend(fluidSynth_, s, bend);
    }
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

void StageAudioEngine::setPreferredDeviceId(int deviceId) {
    preferredDeviceId_.store(deviceId >= 0 ? deviceId : -1, std::memory_order_release);
}

void StageAudioEngine::setSlotExpression(int slotIndex, float expression) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    const float clamped = std::clamp(expression, 0.0f, 1.0f);
    slotConfigs_[slotIndex].expression.store(clamped, std::memory_order_release);
    slotConfigVersions_[slotIndex].fetch_add(1, std::memory_order_acq_rel);
}

void StageAudioEngine::setSlotParam(int slotIndex, int parameter, float value) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    auto& config = slotConfigs_[slotIndex];
    switch (parameter) {
        case 0: config.cutoff.store(std::clamp(value, 0.05f, 1.0f), std::memory_order_release); break;
        case 1: config.resonance.store(std::clamp(value, 0.0f, 1.0f), std::memory_order_release); break;
        case 2: config.attack.store(std::clamp(value, 0.0f, 1.0f), std::memory_order_release); break;
        case 3: config.release.store(std::clamp(value, 0.0f, 1.0f), std::memory_order_release); break;
        case 4: config.reverbSend.store(std::clamp(value, 0.0f, 1.0f), std::memory_order_release); break;
        case 5: config.chorusSend.store(std::clamp(value, 0.0f, 1.0f), std::memory_order_release); break;
        case 6: config.pan.store(std::clamp(value, -1.0f, 1.0f), std::memory_order_release); return;
        case 7: setSlotExpression(slotIndex, value); return;
        default: return;
    }
    slotConfigVersions_[slotIndex].fetch_add(1, std::memory_order_acq_rel);
}

void StageAudioEngine::setSlotTranspose(int slotIndex, int semitones) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    slotConfigs_[slotIndex].transposeSemitones.store(std::clamp(semitones, -36, 36), std::memory_order_release);
}

void StageAudioEngine::setSlotKeyRange(int slotIndex, int minNote, int maxNote) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    int low = std::clamp(minNote, 0, 127);
    int high = std::clamp(maxNote, 0, 127);
    if (low > high) std::swap(low, high);
    slotConfigs_[slotIndex].minNote.store(low, std::memory_order_release);
    slotConfigs_[slotIndex].maxNote.store(high, std::memory_order_release);
}

void StageAudioEngine::setSlotVelocityCurve(int slotIndex, int curve) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    slotConfigs_[slotIndex].velocityCurve.store(std::clamp(curve, 0, 3), std::memory_order_release);
}

void StageAudioEngine::applySlotGenerators(int slotIndex) {
    if (fluidSynth_ == nullptr || slotIndex < 0 || slotIndex >= kNumSlots) return;
    const auto& config = slotConfigs_[slotIndex];
    const float cutoff = config.cutoff.load(std::memory_order_acquire);
    const float resonance = config.resonance.load(std::memory_order_acquire);
    const float attack = config.attack.load(std::memory_order_acquire);
    const float release = config.release.load(std::memory_order_acquire);

    // SoundFont generator units: filter cutoff in cents, filter Q in centibels,
    // and volume-envelope times in timecents.
    fluid_synth_set_gen(fluidSynth_, slotIndex, GEN_FILTERFC, -11000.0f + cutoff * 11000.0f);
    fluid_synth_set_gen(fluidSynth_, slotIndex, GEN_FILTERQ, resonance * 960.0f);
    // Keep the envelope range practical for a live instrument: 2400 timecents ~= 4 seconds.
    fluid_synth_set_gen(fluidSynth_, slotIndex, GEN_VOLENVATTACK, attack * 2400.0f);
    fluid_synth_set_gen(fluidSynth_, slotIndex, GEN_VOLENVRELEASE, release * 2400.0f);
    fluid_synth_cc(fluidSynth_, slotIndex, 91,
        midi7(config.reverbSend.load(std::memory_order_acquire) * reverbAmount_.load() * 127.0f));
    fluid_synth_cc(fluidSynth_, slotIndex, 93,
        midi7(config.chorusSend.load(std::memory_order_acquire) * chorusAmount_.load() * 127.0f));
    fluid_synth_cc(fluidSynth_, slotIndex, 11,
        midi7(config.expression.load(std::memory_order_acquire) * 127.0f));
}

void StageAudioEngine::setSlotParams(int slotIndex, float cutoff, float resonance,
                                     float attack, float release, float reverbSend,
                                     float chorusSend, float eqLow, float eqHigh) {
    if (slotIndex < 0 || slotIndex >= kNumSlots) return;
    auto& config = slotConfigs_[slotIndex];
    config.cutoff.store(std::clamp(cutoff, 0.05f, 1.0f), std::memory_order_release);
    config.resonance.store(std::clamp(resonance, 0.0f, 1.0f), std::memory_order_release);
    config.attack.store(std::clamp(attack, 0.0f, 1.0f), std::memory_order_release);
    config.release.store(std::clamp(release, 0.0f, 1.0f), std::memory_order_release);
    config.reverbSend.store(std::clamp(reverbSend, 0.0f, 1.0f), std::memory_order_release);
    config.chorusSend.store(std::clamp(chorusSend, 0.0f, 1.0f), std::memory_order_release);
    config.eqLow.store(std::clamp(eqLow, -12.0f, 12.0f), std::memory_order_release);
    config.eqHigh.store(std::clamp(eqHigh, -12.0f, 12.0f), std::memory_order_release);
    slotConfigVersions_[slotIndex].fetch_add(1, std::memory_order_acq_rel);
}

void StageAudioEngine::setMasterVolume(float volume) {
    masterVolume_.store(std::clamp(volume, 0.0f, 1.25f), std::memory_order_release);
}

void StageAudioEngine::setLimiterEnabled(bool enabled) {
    limiterEnabled_.store(enabled, std::memory_order_release);
}

void StageAudioEngine::setReverbAmount(float amount) {
    const float clamped = std::clamp(amount, 0.0f, 1.0f);
    reverbAmount_.store(clamped, std::memory_order_release);
    fxVersion_.fetch_add(1, std::memory_order_acq_rel);
}

void StageAudioEngine::setChorusAmount(float amount) {
    const float clamped = std::clamp(amount, 0.0f, 1.0f);
    chorusAmount_.store(clamped, std::memory_order_release);
    fxVersion_.fetch_add(1, std::memory_order_acq_rel);
}

void StageAudioEngine::setMasterEq(float lowDb, float highDb) {
    masterEqLow_.store(std::clamp(lowDb, -12.0f, 12.0f), std::memory_order_release);
    masterEqHigh_.store(std::clamp(highDb, -12.0f, 12.0f), std::memory_order_release);
}

float StageAudioEngine::getEstimatedLatencyMs() const {
    const int rate = std::max(1, sampleRate_.load(std::memory_order_acquire));
    const int frames = std::max(1, bufferFrames_.load(std::memory_order_acquire));
    return (static_cast<float>(frames * 2) / static_cast<float>(rate)) * 1000.0f;
}

void StageAudioEngine::applyChannelControls() {
    bool anySolo = false;
    for (int s = 0; s < kNumSlots; ++s) {
        if (slotConfigs_[s].solo.load(std::memory_order_acquire)) {
            anySolo = true;
            break;
        }
    }

    for (int s = 0; s < kNumSlots; ++s) {
        const auto& config = slotConfigs_[s];
        const bool active = config.enabled.load(std::memory_order_acquire) &&
            (!anySolo || config.solo.load(std::memory_order_acquire));
        const float volume = active ? config.volume.load(std::memory_order_acquire) : 0.0f;
        const int volumeCc = midi7(volume * 127.0f);
        const int panCc = midi7((config.pan.load(std::memory_order_acquire) + 1.0f) * 63.5f);
        if (volumeCc != lastVolumeCc_[s]) {
            fluid_synth_cc(fluidSynth_, s, 7, volumeCc);
            lastVolumeCc_[s] = volumeCc;
        }
        if (panCc != lastPanCc_[s]) {
            fluid_synth_cc(fluidSynth_, s, 10, panCc);
            lastPanCc_[s] = panCc;
        }

        const uint32_t version = slotConfigVersions_[s].load(std::memory_order_acquire);
        if (version != appliedSlotConfigVersions_[s]) {
            applySlotGenerators(s);
            appliedSlotConfigVersions_[s] = version;
        }
    }

    const uint32_t fxVersion = fxVersion_.load(std::memory_order_acquire);
    if (fxVersion != appliedFxVersion_) {
        for (int s = 0; s < kNumSlots; ++s) {
            fluid_synth_cc(fluidSynth_, s, 91,
                midi7(slotConfigs_[s].reverbSend.load() * reverbAmount_.load() * 127.0f));
            fluid_synth_cc(fluidSynth_, s, 93,
                midi7(slotConfigs_[s].chorusSend.load() * chorusAmount_.load() * 127.0f));
        }
        appliedFxVersion_ = fxVersion;
    }
}

void StageAudioEngine::applyMasterDsp(float* stereoBuf, int numFrames) {
    const float masterVolume = masterVolume_.load(std::memory_order_acquire);
    const bool limiter = limiterEnabled_.load(std::memory_order_acquire);
    const float lowGain = std::pow(10.0f, masterEqLow_.load(std::memory_order_acquire) / 20.0f) - 1.0f;
    const float highGain = std::pow(10.0f, masterEqHigh_.load(std::memory_order_acquire) / 20.0f) - 1.0f;

    float maxLeft = 0.0f;
    float maxRight = 0.0f;
    for (int i = 0; i < numFrames; ++i) {
        float left = stereoBuf[i * 2];
        float right = stereoBuf[i * 2 + 1];

        masterLpL_ += 0.025f * (left - masterLpL_);
        masterLpR_ += 0.025f * (right - masterLpR_);
        masterHpL_ += 0.35f * (left - masterHpL_);
        masterHpR_ += 0.35f * (right - masterHpR_);

        left += masterLpL_ * lowGain + (left - masterHpL_) * highGain;
        right += masterLpR_ * lowGain + (right - masterHpR_) * highGain;
        left *= masterVolume;
        right *= masterVolume;

        if (limiter) {
            left = std::tanh(left * 1.08f);
            right = std::tanh(right * 1.08f);
        }

        stereoBuf[i * 2] = left;
        stereoBuf[i * 2 + 1] = right;
        maxLeft = std::max(maxLeft, std::abs(left));
        maxRight = std::max(maxRight, std::abs(right));
    }

    const float previousLeft = peakL_.load(std::memory_order_relaxed);
    const float previousRight = peakR_.load(std::memory_order_relaxed);
    peakL_.store(std::max(maxLeft, previousLeft * 0.86f), std::memory_order_relaxed);
    peakR_.store(std::max(maxRight, previousRight * 0.86f), std::memory_order_relaxed);
}

oboe::DataCallbackResult StageAudioEngine::onAudioReady(
    oboe::AudioStream* audioStream, void* audioData, int32_t numFrames) {
    const auto start = std::chrono::steady_clock::now();
    if (audioStream == nullptr || audioData == nullptr || numFrames <= 0) {
        return oboe::DataCallbackResult::Continue;
    }

    const int channelCount = audioStream->getChannelCount();
    const oboe::AudioFormat format = audioStream->getFormat();
    if (channelCount <= 0 ||
        (format != oboe::AudioFormat::Float && format != oboe::AudioFormat::I16)) {
        return oboe::DataCallbackResult::Stop;
    }

    const size_t outputSamples = static_cast<size_t>(numFrames) * channelCount;
    if (format == oboe::AudioFormat::Float) {
        std::fill(static_cast<float*>(audioData), static_cast<float*>(audioData) + outputSamples, 0.0f);
    } else {
        std::fill(static_cast<int16_t*>(audioData), static_cast<int16_t*>(audioData) + outputSamples, 0);
    }

    // Isolated output-path diagnostic: a 440 Hz sine wave bypasses FluidSynth,
    // SoundFonts, MIDI and the synth mutex. If this is audible, Oboe output works.
    if (testToneEnabled_.load(std::memory_order_acquire)) {
        constexpr float kTwoPi = 6.28318530717958647692f;
        constexpr float kFrequencyHz = 440.0f;
        constexpr float kAmplitude = 0.12f;
        const int rate = std::max(1, audioStream->getSampleRate());
        const float phaseStep = kTwoPi * kFrequencyHz / static_cast<float>(rate);
        float peak = 0.0f;
        for (int frame = 0; frame < numFrames; ++frame) {
            const float sample = std::sin(testTonePhase_) * kAmplitude;
            testTonePhase_ += phaseStep;
            if (testTonePhase_ >= kTwoPi) testTonePhase_ -= kTwoPi;
            peak = std::max(peak, std::abs(sample));
            for (int channel = 0; channel < channelCount; ++channel) {
                const size_t index = static_cast<size_t>(frame) * channelCount + channel;
                if (format == oboe::AudioFormat::Float) {
                    static_cast<float*>(audioData)[index] = sample;
                } else {
                    static_cast<int16_t*>(audioData)[index] =
                        static_cast<int16_t>(sample * 32767.0f);
                }
            }
        }
        peakL_.store(peak, std::memory_order_relaxed);
        peakR_.store(peak, std::memory_order_relaxed);
        return oboe::DataCallbackResult::Continue;
    }

    if (!synthMutex_.try_lock()) {
        callbackSilenceCount_.fetch_add(1, std::memory_order_relaxed);
        return oboe::DataCallbackResult::Continue;
    }
    if (fluidSynth_ == nullptr) {
        callbackSilenceCount_.fetch_add(1, std::memory_order_relaxed);
        synthMutex_.unlock();
        return oboe::DataCallbackResult::Continue;
    }

    applyChannelControls();
    processAudioCommands();
    int offset = 0;
    bool renderOk = true;
    while (offset < numFrames) {
        const int frames = std::min(kRenderChunkFrames, numFrames - offset);
        const int result = fluid_synth_write_float(
            fluidSynth_, frames,
            renderScratch_.data(), 0, 1,
            renderScratch_.data() + kRenderChunkFrames, 0, 1);
        if (result != FLUID_OK) {
            renderOk = false;
            break;
        }

        for (int i = 0; i < frames; ++i) {
            outputScratch_[i * 2] = renderScratch_[i];
            outputScratch_[i * 2 + 1] = renderScratch_[kRenderChunkFrames + i];
        }
        applyMasterDsp(outputScratch_.data(), frames);

        for (int i = 0; i < frames; ++i) {
            const float left = outputScratch_[i * 2];
            const float right = outputScratch_[i * 2 + 1];
            if (format == oboe::AudioFormat::Float) {
                auto* out = static_cast<float*>(audioData) + static_cast<size_t>(offset + i) * channelCount;
                if (channelCount == 1) {
                    out[0] = 0.5f * (left + right);
                } else {
                    out[0] = left;
                    out[1] = right;
                    for (int ch = 2; ch < channelCount; ++ch) out[ch] = 0.0f;
                }
            } else {
                auto* out = static_cast<int16_t*>(audioData) + static_cast<size_t>(offset + i) * channelCount;
                if (channelCount == 1) {
                    out[0] = static_cast<int16_t>(std::clamp(0.5f * (left + right), -1.0f, 1.0f) * 32767.0f);
                } else {
                    out[0] = static_cast<int16_t>(std::clamp(left, -1.0f, 1.0f) * 32767.0f);
                    out[1] = static_cast<int16_t>(std::clamp(right, -1.0f, 1.0f) * 32767.0f);
                    for (int ch = 2; ch < channelCount; ++ch) out[ch] = 0;
                }
            }
        }
        offset += frames;
    }
    synthMutex_.unlock();

    if (!renderOk) {
        renderErrors_.fetch_add(1, std::memory_order_relaxed);
        if (format == oboe::AudioFormat::Float) {
            std::fill(static_cast<float*>(audioData), static_cast<float*>(audioData) + outputSamples, 0.0f);
        } else {
            std::fill(static_cast<int16_t*>(audioData), static_cast<int16_t*>(audioData) + outputSamples, 0);
        }
    }

    const auto end = std::chrono::steady_clock::now();
    const double elapsedUs = std::chrono::duration<double, std::micro>(end - start).count();
    const double budgetUs = (static_cast<double>(numFrames) /
        static_cast<double>(std::max(1, sampleRate_.load(std::memory_order_relaxed)))) * 1e6;
    const float load = static_cast<float>(std::clamp(
        elapsedUs / std::max(1.0, budgetUs) * 100.0, 0.0, 100.0));
    if (elapsedUs > budgetUs) callbackOverruns_.fetch_add(1, std::memory_order_relaxed);
    const float previousCpu = cpuLoad_.load(std::memory_order_relaxed);
    cpuLoad_.store(previousCpu * 0.85f + load * 0.15f, std::memory_order_relaxed);

    return oboe::DataCallbackResult::Continue;
}

void StageAudioEngine::onErrorAfterClose(
    oboe::AudioStream* /*audioStream*/, oboe::Result error) {
    LOGW("Oboe stream closed with error %s; scheduling bounded recovery",
         oboe::convertToText(error));
    streamRunning_.store(false, std::memory_order_release);
    if (shuttingDown_.load(std::memory_order_acquire) ||
        !recoveryAllowed_.load(std::memory_order_acquire)) {
        return;
    }
    {
        std::lock_guard<std::mutex> lock(recoveryMutex_);
        recoveryGeneration_ = streamGeneration_.load(std::memory_order_acquire);
        recoveryPending_ = true;
    }
    recoveryCv_.notify_one();
}

void StageAudioEngine::recoveryLoop() {
    std::unique_lock<std::mutex> lock(recoveryMutex_);
    while (!recoveryStop_) {
        recoveryCv_.wait(lock, [this] { return recoveryStop_ || recoveryPending_; });
        if (recoveryStop_) break;

        const uint64_t generation = recoveryGeneration_;
        recoveryPending_ = false;
        lock.unlock();

        bool recovered = false;
        for (int attempt = 0; attempt < 3; ++attempt) {
            if (shuttingDown_.load(std::memory_order_acquire) ||
                !recoveryAllowed_.load(std::memory_order_acquire) ||
                streamGeneration_.load(std::memory_order_acquire) != generation) {
                break;
            }

            {
                std::lock_guard<std::mutex> streamLock(streamMutex_);
                if (shuttingDown_.load(std::memory_order_acquire) ||
                    !recoveryAllowed_.load(std::memory_order_acquire) ||
                    streamGeneration_.load(std::memory_order_acquire) != generation ||
                    streamRunning_.load(std::memory_order_acquire)) {
                    break;
                }

                const int buffer = std::clamp(bufferFrames_.load(std::memory_order_acquire), 32, 1024);
                recovered = openStreamInternal(false, buffer);
                if (!recovered && preferredDeviceId_.exchange(-1, std::memory_order_acq_rel) >= 0) {
                    recovered = openStreamInternal(false, buffer);
                }
                if (!recovered) recovered = openStreamInternal(false, 256);
            }

            if (recovered) break;
            std::this_thread::sleep_for(std::chrono::milliseconds(100 * (attempt + 1)));
        }

        if (!recovered && recoveryAllowed_.load(std::memory_order_acquire) &&
            streamGeneration_.load(std::memory_order_acquire) == generation) {
            LOGE("Automatic Oboe recovery exhausted its retry budget");
        }
        lock.lock();
    }
}
