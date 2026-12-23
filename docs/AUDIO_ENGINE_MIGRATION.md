# KEYS HBT — Audio engine and factory SoundFont plan

## Current implementation

- Oboe remains the low-latency Android audio output.
- TinySoundFont (TSF) currently renders the loaded SF2 files.
- The engine keeps eight independent parts with volume, pan, mute/solo, key range, velocity curve, transpose, global effects and per-part DSP.
- The Stage UI now exposes only per-part parameters that the current DSP actually applies: cutoff/tone, low EQ, high EQ, reverb send and chorus send. ADSR and resonance are intentionally not presented as functional controls yet; TSF does not provide the required full SoundFont modulator behavior.

## Why the factory bank is on hold

GeneralUser GS makes substantial use of SoundFont modulators. Its author warns that TinySoundFont does not implement those modulators reliably, so bundling the bank before changing the synthesizer would produce incorrect or inconsistent presets.

The bank's license permits software use, but its author also notes uncertainty about the provenance of some inherited samples. That provenance should be reviewed before redistributing it in a commercial product.

## Target engine: FluidSynth

The current upstream release evaluated for this migration is FluidSynth 2.6.4. FluidSynth documents Android support, including Oboe output, SoundFont 2.04 modulator support and a current NDK/vcpkg build process.

Planned migration sequence:

1. Build and package official shared FluidSynth binaries for both supported ABIs: arm64-v8a and armeabi-v7a.
2. Keep FluidSynth dynamically linked and ship its notices, corresponding LGPL-2.1 license text, source offer/source changes if any, and the required relinking/replaceability compliance.
3. Put a thin FluidSynth adapter behind the existing native engine boundary; do not change the Compose/WebView Stage UI or its eight-part mixer contract.
4. Map each Stage part to an isolated FluidSynth instance or an equivalently isolated channel/routing arrangement. Verify that part effects, presets, note lifecycle and crossfades do not interfere.
5. Render into the existing Oboe callback path; do not open a second independent audio output stream.
6. Test real hardware for latency, CPU, memory, polyphony, note-off/sustain behavior, sample-rate changes and 16 KB ELF alignment.
7. Only after the engine passes those tests, select and bundle a factory SoundFont whose complete sample provenance and redistribution terms are suitable. Include its exact license and attribution.
8. Add the in-app Sound Store only after the offline factory bank and import flow are stable.

## References

- FluidSynth Android support: https://github.com/FluidSynth/fluidsynth/blob/v2.6.4/doc/android/README.md
- FluidSynth Android build guide: https://www.fluidsynth.org/wiki/BuildingForAndroid/
- FluidSynth 2.6.4 release: https://github.com/FluidSynth/fluidsynth/releases/tag/v2.6.4
- FluidSynth LGPL-2.1 licensing FAQ: https://www.fluidsynth.org/wiki/LicensingFAQ/
- GeneralUser GS official page: https://www.schristiancollins.com/generaluser.php
- TinySoundFont upstream implementation: https://github.com/schellingb/TinySoundFont/blob/master/tsf.h
