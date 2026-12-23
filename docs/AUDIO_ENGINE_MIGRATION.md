# KEYS HBT — Audio engine and SoundFont compatibility plan

## Current state

The Android app currently uses Oboe for low-latency audio output and TinySoundFont (TSF) for SF2 playback. TSF is lightweight and useful for basic SoundFont banks, but the upstream TSF source explicitly lists SoundFont modulators as not implemented.

## Why the first proposed bank is on hold

GeneralUser GS 2.0.3 relies on SoundFont 2.01 modulators and advanced filter behavior. Its author explicitly lists TinySoundFont as poorly compatible and warns that many presets will render incorrectly. Bundling that bank before changing the synth would create a misleading factory library and poor audio quality.

## Recommended direction

Evaluate FluidSynth 2.3 or newer as the primary SoundFont engine. The upstream project documents Android support with Oboe and provides an Android NDK/vcpkg build process. It also documents the required shared libraries and asset-loader options.

Before adopting it:
1. Build shared libraries for the app's supported ABIs (arm64-v8a and armeabi-v7a).
2. Integrate the FluidSynth C API behind the existing JNI/AudioEngineAdapter boundary.
3. Preserve the existing eight-slot mixer, note-on/off, sustain, pitch bend, volume, pan, transpose, and effects controls.
4. Test real-time latency, CPU use, polyphony, memory use, and audio output on physical Android hardware.
5. Review LGPL-2.1 obligations and dynamic-linking/distribution requirements before shipping.
6. Only then bundle a factory SoundFont such as GeneralUser GS 2.0.3, with its license and attribution, and add the in-app Sound Store.

## References

- FluidSynth Android support: https://github.com/FluidSynth/fluidsynth/blob/master/doc/android/README.md
- FluidSynth Android build guide: https://www.fluidsynth.org/wiki/BuildingForAndroid/
- GeneralUser GS compatibility notes: https://github.com/mrbumpy409/GeneralUser-GS/blob/main/documentation/README.md
- TinySoundFont upstream implementation status: https://github.com/schellingb/TinySoundFont/blob/main/tsf.h
