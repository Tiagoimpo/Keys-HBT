# KEYS HBT — Audio engine and SoundFont library

## Current implementation

- Android audio output remains on Oboe in low-latency mode.
- The native synthesizer has been migrated from TinySoundFont to the official FluidSynth 2.6.4 shared libraries.
- The engine uses one FluidSynth instance with eight MIDI channels, one channel per Stage slot. Each slot can load a different SF2 SoundFont and select its own bank/program preset.
- Presets are enumerated from the loaded SoundFont. Note-on/off, sustain, pitch bend, volume, pan, filter cutoff, resonance, attack, release, reverb send and chorus send are routed through FluidSynth.
- FluidSynth renders stereo float audio inside the existing Oboe callback using `fluid_synth_write_float`. The app does not open a second audio output stream.
- The Stage interface keeps its eight-channel mixer and master output controls. Per-slot EQ and TSF-specific crossfade behavior were removed; master EQ and limiter remain.
- CI downloads the official Android 2.6.4 package and packages shared libraries for `arm64-v8a` and `armeabi-v7a`. FluidSynth is dynamically linked.
- The app includes the FluidSynth LGPL-2.1 license notice and third-party notices.

## SoundFont library

- SF2 import uses Android's document picker, copies the file into the app's private `files/sound_library` folder, and checks the RIFF/SFBK header before adding it to the library.
- The in-app Sound Store currently has eleven CC0 SF2 downloads covering piano, organ, electric piano, synth pad, strings, guitar, kalimba, bass and percussion.
- Downloads are stored locally and activated after validation.
- The app opens the SoundFont library on first launch if no SF2 is installed, lets the user assign a bank to any of the eight Stage parts, and restores those per-part assignments on later launches.
- Imported and downloaded banks are not redistributed in the APK; users choose what to install.

## Remaining validation before a public release

1. Install the generated APK on physical Android devices and verify that FluidSynth loads at runtime, plays notes, and restores the active SF2 after relaunch.
2. Measure actual audio latency, CPU and memory use with small and large SoundFonts, including several simultaneously loaded banks and high polyphony.
3. Test sustain, pitch bend, note-off, channel mute/solo, bank/program selection, filter and envelope controls on a MIDI keyboard and the on-screen keyboard.
4. CI enables flexible 16 KB page sizes in the NDK, checks every arm64-v8a shared library inside the final APK for ELF LOAD-segment alignment of 0x4000 or higher, and verifies APK ZIP alignment with zipalign; still verify startup on Android 15+ devices with 16 KB page sizes.
5. Test malformed, truncated and very large SF2 files, interrupted downloads, no-network first launch, and low-storage conditions.
6. Confirm the target device sample rate and add an explicit FluidSynth recreation/resampling strategy if the Oboe stream does not run at 48 kHz.
7. Complete LGPL and dependency license/relinking review before commercial distribution.

## References

- FluidSynth 2.6.4 Android support: https://github.com/FluidSynth/fluidsynth/blob/v2.6.4/doc/android/README.md
- FluidSynth Android build guide: https://www.fluidsynth.org/wiki/BuildingForAndroid/
- FluidSynth 2.6.4 release: https://github.com/FluidSynth/fluidsynth/releases/tag/v2.6.4
- FluidSynth LGPL-2.1 licensing FAQ: https://www.fluidsynth.org/wiki/LicensingFAQ/
- SoundFont catalog and CC0 details: https://simplesoundbank.com/soundfonts/
