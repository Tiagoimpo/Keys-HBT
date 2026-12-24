# Mapa de módulos — KEYS HBT

## Caminho ativo

| Responsabilidade | Arquivo |
|---|---|
| Activity, ciclo de vida, restauração e dono da conexão MIDI | `app/src/main/java/com/keyshbt/app/MainActivity.kt` |
| Tela principal da workstation | `app/src/main/java/com/keyshbt/app/ui/TMWebWorkstationScreen.kt` |
| Ponte JavaScript ↔ Kotlin | `app/src/main/java/com/keyshbt/app/ui/TMWebBridge.kt` |
| Interface principal HTML | `app/src/main/assets/tm_timbres_workstation.html` |
| Fachada do motor de áudio | `app/src/main/java/com/keyshbt/app/piano/AudioEngineAdapter.kt` |
| JNI | `app/src/main/cpp/jni_bridge.cpp` |
| Motor FluidSynth/Oboe | `app/src/main/cpp/stage_engine.cpp`, `stage_engine.h` |
| Biblioteca SF2 | `app/src/main/java/com/keyshbt/app/soundlibrary/SoundLibraryModule.kt`, `SoundLibraryCatalog.kt` |
| Configuração de áudio e MIDI | `app/src/main/java/com/keyshbt/app/settings/audio_midi/SettingsAudioMidiModule.kt` |
| Roteamento de saída | `app/src/main/java/com/keyshbt/app/settings/audio_midi/AudioDeviceRouter.kt` |
| Conexão e parser MIDI | `app/src/main/java/com/keyshbt/app/settings/audio_midi/MidiHardwareBridge.kt` |
| Aprendizado MIDI | `app/src/main/java/com/keyshbt/app/settings/audio_midi/MidiDeviceHub.kt` |
| Aplicação dos mapeamentos | `app/src/main/java/com/keyshbt/app/midi/MidiControllerManager.kt` |
| Atualizador | `app/src/main/java/com/keyshbt/app/update/AppUpdateManager.kt` |

## Persistência

- SF2, favoritos e associação de timbre por PART: `SoundLibraryCatalogStore` em `soundlibrary/SoundLibraryCatalog.kt`.
- Regras MIDI: `MidiMappingStore` em `settings/audio_midi/MidiDeviceHub.kt`.
- Configuração de buffer e áudio: `AudioMidiConfigStore` em `settings/audio_midi/AudioMidiConfig.kt`.
- Rota de saída e PART ativa: `AudioDeviceRouter` e `MidiHardwareBridge`.
- `PianoSlotStore` é um espelho de compatibilidade, não a fonte principal do catálogo SF2.

## Legado / não usado pela tela principal

- `HomeDashboard.kt`
- `fadersknobs/FaderKnobModule.kt`
- `piano/PianoModule.kt` (marcado `@Deprecated`; não administra MIDI)
- `data/PianoLibraryStore.kt` (armazenamento somente em memória)
- `midi/MidiAutoMapManager.kt` (stub antigo; use `MidiLearnState` e `MidiControllerManager`)
- Componentes Compose antigos de piano, knobs, faders e Stage.

Não adicione uma segunda conexão MIDI ou um segundo stream de áudio à tela principal. A integração deve passar pelos módulos ativos listados acima.
