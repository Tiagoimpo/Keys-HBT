#include "stage_engine.h"

#include <jni.h>
#include <memory>
#include <string>

namespace {
std::unique_ptr<StageAudioEngine>& engineInstance() {
    static std::unique_ptr<StageAudioEngine> instance = std::make_unique<StageAudioEngine>();
    return instance;
}

std::string jstringToStd(JNIEnv* env, jstring str) {
    if (!str) return "";
    const char* chars = env->GetStringUTFChars(str, nullptr);
    if (!chars) return "";
    std::string out(chars);
    env->ReleaseStringUTFChars(str, chars);
    return out;
}
} // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeStartEngine(
    JNIEnv* /*env*/, jobject /*thiz*/, jboolean preferExclusive, jint preferredBufferFrames) {
    return engineInstance()->startEngine(preferExclusive == JNI_TRUE, preferredBufferFrames) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetTestTone(JNIEnv* /*env*/, jobject /*thiz*/, jboolean enabled) {
    engineInstance()->setTestToneEnabled(enabled == JNI_TRUE);
}

JNIEXPORT jstring JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetLastAudioError(JNIEnv* env, jobject /*thiz*/) {
    const std::string error = engineInstance()->getLastAudioError();
    return env->NewStringUTF(error.c_str());
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeStopEngine(JNIEnv* /*env*/, jobject /*thiz*/) {
    engineInstance()->stopEngine();
}

JNIEXPORT jboolean JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeIsRunning(JNIEnv* /*env*/, jobject /*thiz*/) {
    return engineInstance()->isRunning() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeLoadSoundFont(
    JNIEnv* env, jobject /*thiz*/, jint slotIndex, jstring filePath, jint presetIndex) {
    std::string path = jstringToStd(env, filePath);
    if (path.empty()) return JNI_FALSE;
    return engineInstance()->loadSoundFont(slotIndex, path, presetIndex) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetPresetCount(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex) {
    return engineInstance()->getPresetCount(slotIndex);
}

JNIEXPORT jstring JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetPresetName(
    JNIEnv* env, jobject /*thiz*/, jint slotIndex, jint presetIndex) {
    std::string name = engineInstance()->getPresetName(slotIndex, presetIndex);
    return env->NewStringUTF(name.c_str());
}

JNIEXPORT jboolean JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSelectPreset(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jint presetIndex) {
    return engineInstance()->selectPreset(slotIndex, presetIndex) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeNoteOn(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jint note, jint velocity) {
    engineInstance()->noteOn(slotIndex, note, velocity);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeNoteOff(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jint note) {
    engineInstance()->noteOff(slotIndex, note);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeAllNotesOff(JNIEnv* /*env*/, jobject /*thiz*/) {
    engineInstance()->allNotesOff();
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSustain(
    JNIEnv* /*env*/, jobject /*thiz*/, jboolean down) {
    engineInstance()->setSustain(down == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetPitchBend(
    JNIEnv* /*env*/, jobject /*thiz*/, jfloat normValue) {
    engineInstance()->setPitchBend(normValue);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSlotEnabled(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jboolean enabled) {
    engineInstance()->setSlotEnabled(slotIndex, enabled == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSlotSolo(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jboolean solo) {
    engineInstance()->setSlotSolo(slotIndex, solo == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSlotVolume(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jfloat volume) {
    engineInstance()->setSlotVolume(slotIndex, volume);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSlotPan(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jfloat pan) {
    engineInstance()->setSlotPan(slotIndex, pan);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetPreferredDeviceId(
    JNIEnv* /*env*/, jobject /*thiz*/, jint deviceId) {
    engineInstance()->setPreferredDeviceId(deviceId);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSlotExpression(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jfloat expression) {
    engineInstance()->setSlotExpression(slotIndex, expression);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSlotParam(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jint parameter, jfloat value) {
    engineInstance()->setSlotParam(slotIndex, parameter, value);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSlotTranspose(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jint semitones) {
    engineInstance()->setSlotTranspose(slotIndex, semitones);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSlotKeyRange(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jint minNote, jint maxNote) {
    engineInstance()->setSlotKeyRange(slotIndex, minNote, maxNote);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSlotVelocityCurve(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slotIndex, jint curve) {
    engineInstance()->setSlotVelocityCurve(slotIndex, curve);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetSlotParams(
    JNIEnv* /*env*/, jobject /*thiz*/,
    jint slotIndex,
    jfloat cutoff,
    jfloat resonance,
    jfloat attack,
    jfloat release,
    jfloat reverbSend,
    jfloat chorusSend,
    jfloat eqLow,
    jfloat eqHigh
) {
    engineInstance()->setSlotParams(
        slotIndex, cutoff, resonance, attack, release, reverbSend, chorusSend, eqLow, eqHigh
    );
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetMasterVolume(
    JNIEnv* /*env*/, jobject /*thiz*/, jfloat volume) {
    engineInstance()->setMasterVolume(volume);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetLimiterEnabled(
    JNIEnv* /*env*/, jobject /*thiz*/, jboolean enabled) {
    engineInstance()->setLimiterEnabled(enabled == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetReverbAmount(
    JNIEnv* /*env*/, jobject /*thiz*/, jfloat amount) {
    engineInstance()->setReverbAmount(amount);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetChorusAmount(
    JNIEnv* /*env*/, jobject /*thiz*/, jfloat amount) {
    engineInstance()->setChorusAmount(amount);
}

JNIEXPORT void JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeSetMasterEq(
    JNIEnv* /*env*/, jobject /*thiz*/, jfloat lowDb, jfloat highDb) {
    engineInstance()->setMasterEq(lowDb, highDb);
}

JNIEXPORT jint JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetSampleRate(JNIEnv* /*env*/, jobject /*thiz*/) {
    return engineInstance()->getSampleRate();
}

JNIEXPORT jint JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetBufferFrames(JNIEnv* /*env*/, jobject /*thiz*/) {
    return engineInstance()->getBufferFrames();
}

JNIEXPORT jfloat JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetEstimatedLatencyMs(JNIEnv* /*env*/, jobject /*thiz*/) {
    return engineInstance()->getEstimatedLatencyMs();
}

JNIEXPORT jfloat JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetCpuLoadPercent(JNIEnv* /*env*/, jobject /*thiz*/) {
    return engineInstance()->getCpuLoadPercent();
}

JNIEXPORT jint JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetCallbackOverruns(JNIEnv* /*env*/, jobject /*thiz*/) {
    return static_cast<jint>(engineInstance()->getCallbackOverruns());
}

JNIEXPORT jint JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetCallbackSilenceCount(JNIEnv* /*env*/, jobject /*thiz*/) {
    return static_cast<jint>(engineInstance()->getCallbackSilenceCount());
}

JNIEXPORT jint JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetCommandQueueOverflows(JNIEnv* /*env*/, jobject /*thiz*/) {
    return static_cast<jint>(engineInstance()->getCommandQueueOverflows());
}

JNIEXPORT jint JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetRenderErrors(JNIEnv* /*env*/, jobject /*thiz*/) {
    return static_cast<jint>(engineInstance()->getRenderErrors());
}

JNIEXPORT jfloat JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetPeakLeft(JNIEnv* /*env*/, jobject /*thiz*/) {
    return engineInstance()->getPeakLeft();
}

JNIEXPORT jfloat JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeGetPeakRight(JNIEnv* /*env*/, jobject /*thiz*/) {
    return engineInstance()->getPeakRight();
}

JNIEXPORT jboolean JNICALL
Java_com_keyshbt_app_audio_NativeAudioEngine_nativeIsExclusiveMode(JNIEnv* /*env*/, jobject /*thiz*/) {
    return engineInstance()->isExclusiveMode() ? JNI_TRUE : JNI_FALSE;
}

} // extern "C"
