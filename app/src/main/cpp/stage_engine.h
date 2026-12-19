#pragma once

#include <atomic>
#include <array>
#include <cstdint>
#include <memory>
#include <mutex>
#include <string>
#include <vector>
#include <oboe/Oboe.h>

struct SlotConfig {
    std::atomic<bool> enabled{true};
    std::atomic<bool> solo{false};
    std::atomic<float> volume{0.80f};
    std::atomic<float> pan{0.0f};
    std::atomic<int> transposeSemitones{0};
    std::atomic<int> minNote{0};
    std::atomic<int> maxNote{127};
    std::atomic<int> velocityCurve{1}; // 0=Soft, 1=Linear, 2=Hard, 3=Fixed100
    std::atomic<float> cutoff{1.0f};
    std::atomic<float> resonance{0.0f};
    std::atomic<float> attack{0.0f};
    std::atomic<float> release{0.0f};
    std::atomic<float> reverbSend{0.15f};
    std::atomic<float> chorusSend{0.05f};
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

    bool loadSoundFont(int slotIndex, const std::string& filePath, int presetIndex);
    int getPresetCount(int slotIndex);
    std::string getPresetName(int slotIndex, int presetIndex);
    bool selectPreset(int slotIndex, int presetIndex);

    void noteOn(int slotIndex, int note, int velocity);
    void noteOff(int slotIndex, int note);
    void allNotesOff();
    void setSustain(bool down);
    void setPitchBend(float normValue); // -1.0 .. +1.0

    void setSlotEnabled(int slotIndex, bool enabled);
    void setSlotSolo(int slotIndex, bool solo);
    void setSlotVolume(int slotIndex, float volume);
    void setSlotPan(int slotIndex, float pan);
    void setSlotTranspose(int slotIndex, int semitones);
    void setSlotKeyRange(int slotIndex, int minNote, int maxNote);
    void setSlotVelocityCurve(int slotIndex, int curve);
    void setSlotParams(
        int slotIndex,
        float cutoff,
        float resonance,
        float attack,
        float release,
        float reverbSend,
        float chorusSend,
        float eqLow,
        float eqHigh
    );

    void setMasterVolume(float volume);
    void setLimiterEnabled(bool enabled);
    void setReverbAmount(float amount);
    void setChorusAmount(float amount);
    void setMasterEq(float lowDb, float highDb);

    int getSampleRate() const { return sampleRate_.load(std::memory_order_acquire); }
    int getBufferFrames() const { return bufferFrames_.load(std::memory_order_acquire); }
    float getEstimatedLatencyMs() const;
    float getCpuLoadPercent() const { return cpuLoad_.load(std::memory_order_acquire); }
    float getPeakLeft() const { return peakL_.load(std::memory_order_relaxed); }
    float getPeakRight() const { return peakR_.load(std::memory_order_relaxed); }
    bool isExclusiveMode() const { return exclusiveMode_.load(std::memory_order_acquire); }

    oboe::DataCallbackResult onAudioReady(
        oboe::AudioStream* audioStream,
        void* audioData,
        int32_t numFrames
    ) override;

    void onErrorAfterClose(
        oboe::AudioStream* audioStream,
        oboe::Result error
    ) override;

private:
    struct SlotRuntime {
        void* tsfHandle = nullptr;
        std::string loadedPath;
        int currentPreset = 0;
        int noteCount = 0;
        // Simple per-slot lowpass/highshelf state for stereo samples
        float lpStateL = 0.0f;
        float lpStateR = 0.0f;
        float eqLowStateL = 0.0f;
    int pendingPreset = -1;
    int presetXfadePhase = 0; // 0=idle, 1=fadeOut, 2=fadeIn
    float presetXfadeGain = 1.0f;
        float eqLowStateR = 0.0f;
        float eqHighStateL = 0.0f;
        float eqHighStateR = 0.0f;
    };

    int applyVelocityCurve(int rawVel, int curve) const;
    void renderSynthFallback(int slotIndex, float* outStereo, int numFrames);
    void applySlotDsp(int slotIndex, float* stereoBuf, int numFrames);
    void applyMasterDsp(float* stereoBuf, int numFrames);

    bool openStreamInternal(bool exclusive, int preferredBufferFrames);

    std::shared_ptr<oboe::AudioStream> stream_;
    std::mutex streamMutex_;
    std::mutex sfMutex_;

    std::array<SlotConfig, kNumSlots> slotConfigs_;
    std::array<SlotRuntime, kNumSlots> slots_;

    std::atomic<bool> streamRunning_{false};
    std::atomic<bool> exclusiveMode_{false};
    std::atomic<bool> sustainDown_{false};
    std::atomic<bool> limiterEnabled_{true};
    std::atomic<int> sampleRate_{48000};
    std::atomic<int> bufferFrames_{64};
    std::atomic<float> masterVolume_{0.85f};
    std::atomic<float> reverbAmount_{0.22f};
    std::atomic<float> chorusAmount_{0.12f};
    std::atomic<float> masterEqLow_{0.0f};
    std::atomic<float> masterEqHigh_{0.0f};
    std::atomic<float> pitchBend_{0.0f};
    std::atomic<float> cpuLoad_{0.0f};
    std::atomic<float> peakL_{0.0f};
    std::atomic<float> peakR_{0.0f};

    // Stereo delay lines for warm algorithmic reverb & chorus
    static constexpr int kReverbBufSize = 24000;
    static constexpr int kChorusBufSize = 4096;
    std::vector<float> reverbL_;
    std::vector<float> reverbR_;
    int reverbIdx_ = 0;

    std::vector<float> chorusL_;
    std::vector<float> chorusR_;
    int chorusIdx_ = 0;
    float chorusPhase_ = 0.0f;

    float masterLpL_ = 0.0f;
    float masterLpR_ = 0.0f;
    float masterHpL_ = 0.0f;
    float masterHpR_ = 0.0f;

    // Fallback polyphonic oscillator state per slot (when no SF2 is loaded)
    struct FallbackVoice {
        bool active = false;
        int note = -1;
        float phase = 0.0f;
        float env = 0.0f;
        float velGain = 0.25f;
    };
    std::array<std::array<FallbackVoice, 16>, kNumSlots> fallbackVoices_;
    std::array<std::array<bool, 128>, kNumSlots> sustainedNotes_{};

    std::vector<float> scratchBuf_;
};
