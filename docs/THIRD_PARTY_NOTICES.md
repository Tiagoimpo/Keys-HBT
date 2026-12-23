# Third-party notices

## FluidSynth 2.6.4

KEYS HBT uses the official FluidSynth 2.6.4 Android shared-library package:
https://github.com/FluidSynth/fluidsynth/releases/tag/v2.6.4

FluidSynth is licensed under the GNU Lesser General Public License, version 2.1 or (at your option) any later version. The application links to FluidSynth dynamically through separate Android shared libraries. The corresponding license text is shipped in `app/src/main/assets/licenses/FluidSynth-LGPL-2.1.txt`.

Source code and Android build instructions:
- https://github.com/FluidSynth/fluidsynth/tree/v2.6.4
- https://github.com/FluidSynth/fluidsynth/blob/v2.6.4/doc/android/README.md
- https://www.fluidsynth.org/wiki/BuildingForAndroid/

The Android package also contains shared dependencies. Their license texts are packaged under `app/src/main/assets/licenses/`:

| Component | License notice |
|---|---|
| FLAC | Xiph BSD |
| Ogg | Xiph BSD |
| Opus | Xiph BSD |
| libsndfile | LGPL-2.1 |
| Vorbis / VorbisFile / VorbisEnc | Xiph BSD |
| Oboe | Apache-2.0 |
| libc++_shared | Apache-2.0 with LLVM exceptions |

Each dependency remains subject to its own upstream license and copyright notices. Source projects: https://github.com/xiph/flac, https://github.com/xiph/ogg, https://github.com/xiph/opus, https://github.com/libsndfile/libsndfile, https://github.com/xiph/vorbis and https://github.com/google/oboe and https://github.com/llvm/llvm-project/tree/main/libcxx.

## Downloadable SoundFonts

The in-app catalog currently lists eleven SF2 files from simpleSoundbank. Their catalog pages identify them as CC0:
- Upright Piano KW — https://simplesoundbank.com/soundfonts/upright-piano-kw/
- Drawbar Organ — https://simplesoundbank.com/soundfonts/drawbar-organ/
- FM Piano 1 — https://simplesoundbank.com/soundfonts/fm-piano-1/
- Synth Pad Choir — https://simplesoundbank.com/soundfonts/synth-pad-choir/
- Spanish Classical Guitar — https://simplesoundbank.com/soundfonts/spanish-classical-guitar/
- Synth Strings 1 — https://simplesoundbank.com/soundfonts/synth-strings-1/
- Kalimba — https://simplesoundbank.com/soundfonts/kalimba/
- Rock Organ — https://simplesoundbank.com/soundfonts/rock-organ/
- Church Organ — https://simplesoundbank.com/soundfonts/church-organ/
- Lately Bass — https://simplesoundbank.com/soundfonts/lately-bass/
- Synth Percussion — https://simplesoundbank.com/soundfonts/synth-percussion/

Users may also import SF2 files from other sources. The user is responsible for ensuring that they have the right to use and distribute any imported SoundFont.
