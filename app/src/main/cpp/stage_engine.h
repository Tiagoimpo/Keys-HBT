#pragma once

#include <array>
#include <atomic>
#include <condition_variable>
#include <cstdint>
#include <memory>
#include <mutex>
#include <string>
#include <thread>
#include <unordered_map>
#include <vector>

#include <oboe/Oboe.h>
#include <fluidsynth.h>
#include <fluidsynth/gen.h>

struct SlotConfig {
    std::atomic<bool> enabled{true};
    std::atomic<bool> solo{false};
    std::atomic<float> volume{0.80f};
    std::atomic<float> pan{0.0f};
    std::atomic<int> transposeSemitones{0};
    std::atomic<int> minNote{0};
    std::atomic<int> maxNote{127};
    std::atomic<int> velocityCurve{1};
    std::atomic<float> cutoff{1.0f};
    std::atomic<float> resonance{0.0f};
    std::atomic<float> attack{0.0f};
    std::atomic<float> release{0.0f};
    std::atomic<float> reverbSend{0.15f};
    std::atomic<float> chorusSend{0.05f};
    std::atomic<float> expression{1.0f};
    std::atomic<float> eqLow{0.0f};
    std::atomic<float> eqHigh{0.0f};
    std::atomic<int> presetIndex{0};
};

class StageAudioEngine : public oboe::AudioStreamCallback {
public:
    static constexpr int kNumSlots = 8;

    StageAudioEngine();
    ~StageAudioEngine() override;

    bool startEngine(bool preferExclusive = true, int preferredBufferFrames = 64);
    void stopEngine();
    bool isRunning() const { return streamRunning_.load(std::memory_order_acquire); }
    std::string getLastAudioError();
    void setTestToneEnabled(bool enabled);

    bool loadSoundFont(int slotIndex, const std::string& filePath, int presetIndex);
    int getPresetCount(int slotIndex);
    std::string getPresetName(int slotIndex, int presetIndex);
    bool selectPreset(int slotIndex, int presetIndex);

    void noteOn(int slotIndex, int note, int velocity);
    void noteOff(int slotIndex, int note);
    void allNotesOff();
    void setSustain(bool down);
    void setPitchBend(float normValue);

    void setSlotEnabled(int slotIndex, bool enabled);
    void setSlotSolo(int slotIndex, bool solo);
    void setSlotVolume(int slotIndex, float volume);
    void setSlotPan(int slotIndex, float pan);
    void setSlotExpression(int slotIndex, float expression);
    void setSlotParam(int slotIndex, int parameter, float value);
    void setPreferredDeviceId(int deviceId);
    void setSlotTranspose(int slotIndex, int semitones);
    void setSlotKeyRange(int slotIndex, int minNote, int maxNote);
    void setSlotVelocityCurve(int slotIndex, int curve);
    void setSlotParams(int slotIndex, float cutoff, float resonance, float attack,
                       float release, float reverbSend, float chorusSend,
                       float eqLow, float eqHigh);

    void setMasterVolume(float volume);
    void setLimiterEnabled(bool enabled);
    void setReverbAmount(float amount);
    void setChorusAmount(float amount);
    void setMasterEq(float lowDb, float highDb);

    int getSampleRate() const { return sampleRate_.load(std::memory_order_acquire); }
    int getBufferFrames() const { return bufferFrames_.load(std::memory_order_acquire); }
    float getEstimatedLatencyMs() const;
    float getCpuLoadPercent() const { return cpuLoad_.load(std::memory_order_acquire); }
    uint32_t getCallbackOverruns() const { return callbackOverruns_.load(std::memory_order_relaxed); }
    uint32_t getCallbackSilenceCount() const { return callbackSilenceCount_.load(std::memory_order_relaxed); }
    uint32_t getCommandQueueOverflows() const { return commandQueueOverflows_.load(std::memory_order_relaxed); }
    uint32_t getRenderErrors() const { return renderErrors_.load(std::memory_order_relaxed); }
    float getPeakLeft() const { return peakL_.load(std::memory_order_relaxed); }
    float getPeakRight() const { return peakR_.load(std::memory_order_relaxed); }
    bool isExclusiveMode() const { return exclusiveMode_.load(std::memory_order_acquire); }

    oboe::DataCallbackResult onAudioReady(oboe::AudioStream* audioStream,
                                           void* audioData,
                                           int32_t numFrames) override;
    void onErrorAfterClose(oboe::AudioStream* audioStream,
                           oboe::Result error) override;

private:
    struct PresetInfo {
        int bank = 0;
        int program = 0;
        std::string name;
    };

    struct SlotRuntime {
        int soundFontId = -1;
        std::string loadedPath;
        std::vector<PresetInfo> presets;
        int currentPreset = 0;
        int noteCount = 0;
    };

    enum class AudioCommandType : uint8_t { NoteOn, NoteOff, AllNotesOff, Sustain, PitchBend };
    struct AudioCommand {
        AudioCommandType type = AudioCommandType::AllNotesOff;
        int slotIndex = 0;
        int note = 0;
        int value = 0;
        float floatValue = 0.0f;
    };

    int applyVelocityCurve(int rawVel, int curve) const;
    bool openStreamInternal(bool exclusive, int preferredBufferFrames);
    bool rebuildSynthAtSampleRate(int sampleRate);
    void recoveryLoop();
    void enqueueAudioCommand(const AudioCommand& command);
    void processAudioCommands();
    void noteOnLocked(int slotIndex, int note, int velocity);
    void noteOffLocked(int slotIndex, int note);
    void allNotesOffLocked();
    void applyChannelControls();
    void applyMasterDsp(float* stereoBuf, int numFrames);
    void applySlotGenerators(int slotIndex);

    std::shared_ptr<oboe::AudioStream> stream_;
    std::mutex streamMutex_;
    std::string lastAudioError_;
    std::mutex synthMutex_;
    std::mutex commandMutex_;
    std::vector<AudioCommand> commandQueue_;
    std::vector<AudioCommand> commandBuffer_;
    std::mutex recoveryMutex_;
    std::condition_variable recoveryCv_;
    std::thread recoveryThread_;
    bool recoveryStop_ = false;
    bool recoveryPending_ = false;
    uint64_t recoveryGeneration_ = 0;
    std::atomic<uint64_t> streamGeneration_{0};
    std::atomic<bool> recoveryAllowed_{false};
    std::atomic<bool> shuttingDown_{false};

    fluid_settings_t* fluidSettings_ = nullptr;
    fluid_synth_t* fluidSynth_ = nullptr;

    std::array<SlotConfig, kNumSlots> slotConfigs_;
    std::array<SlotRuntime, kNumSlots> slots_;
    std::array<std::atomic<uint32_t>, kNumSlots> slotConfigVersions_{};
    std::array<uint32_t, kNumSlots> appliedSlotConfigVersions_{};
    std::array<int, kNumSlots> lastVolumeCc_{};
    std::array<int, kNumSlots> lastPanCc_{};
    std::atomic<uint32_t> fxVersion_{1};
    uint32_t appliedFxVersion_ = 0;
    std::unordered_map<std::string, int> soundFontIds_;
    // Fixed-capacity note ownership avoids heap allocation in the real-time audio callback.
    std::array<std::array<std::array<int, 16>, 128>, kNumSlots> activeNoteMap_{};
    std::array<std::array<uint8_t, 128>, kNumSlots> activeNoteCounts_{};

    std::atomic<bool> streamRunning_{false};
    std::atomic<bool> testToneEnabled_{false};
    float testTonePhase_ = 0.0f; // Audio callback thread only.
    std::atomic<bool> exclusiveMode_{false};
    std::atomic<bool> sustainDown_{false};
    std::atomic<bool> limiterEnabled_{true};
    int synthSampleRate_ = 48000;
    std::atomic<int> sampleRate_{48000};
    std::atomic<int> preferredDeviceId_{-1};
    std::atomic<int> bufferFrames_{64};
    std::atomic<float> masterVolume_{0.85f};
    std::atomic<float> reverbAmount_{0.22f};
    std::atomic<float> chorusAmount_{0.12f};
    std::atomic<float> masterEqLow_{0.0f};
    std::atomic<float> masterEqHigh_{0.0f};
    std::atomic<float> pitchBend_{0.0f};
    std::atomic<float> cpuLoad_{0.0f};
    std::atomic<uint32_t> callbackOverruns_{0};
    std::atomic<uint32_t> callbackSilenceCount_{0};
    std::atomic<uint32_t> commandQueueOverflows_{0};
    std::atomic<uint32_t> renderErrors_{0};
    std::atomic<float> peakL_{0.0f};
    std::atomic<float> peakR_{0.0f};

    static constexpr int kRenderChunkFrames = 4096;
    std::vector<float> renderScratch_;
    std::vector<float> outputScratch_;
    float masterLpL_ = 0.0f;
    float masterLpR_ = 0.0f;
    float masterHpL_ = 0.0f;
    float masterHpR_ = 0.0f;
};
