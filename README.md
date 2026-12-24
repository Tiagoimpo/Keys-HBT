# KEYS HBT

Aplicativo Android de teclado e workstation para tocar com teclado MIDI USB/OTG, SoundFonts SF2 e saída de áudio de baixa latência.

## Caminho ativo de execução

A tela principal usada pelo aplicativo é a workstation HTML hospedada em uma WebView:

`MainActivity → TMWebWorkstationScreen → TMWebBridge → AudioEngineAdapter → JNI → StageAudioEngine → FluidSynth → Oboe`

O áudio principal usa um único stream Oboe. O motor negocia a taxa de amostragem com o dispositivo e recria o FluidSynth nessa taxa antes de iniciar o stream. Eventos de nota, sustain e pitch bend são encaminhados por uma fila consumida no callback de áudio.

## MIDI

- `MidiHardwareBridge`: conexão USB/OTG, leitura de mensagens MIDI e preservação do canal.
- `MidiControllerManager`: mapeamentos de CC e NOTE para faders, knobs, seleção de PART e panic.
- `MidiLearnState`: aprendizado de CC e nota.
- A tela principal é a única proprietária da conexão MIDI.

## Áudio e timbres

- Oito PARTs, cada uma associada a um canal FluidSynth.
- SoundFonts SF2 e presets são gerenciados pela biblioteca.
- `AudioDeviceRouter`: seleção e persistência da saída.
- `SettingsAudioMidiModule`: configuração de áudio, buffer e MIDI.
- Para tocar ao vivo, prefira interface USB ou fone com fio. Bluetooth normalmente adiciona latência.

## Dados

- `SoundLibraryCatalogStore` (em `soundlibrary/SoundLibraryCatalog.kt`): catálogo, favoritos e associações SF2 por PART.
- `MidiMappingStore`: mapeamentos MIDI.
- `AudioMidiConfigStore` (em `settings/audio_midi/AudioMidiConfig.kt`): configuração de áudio/MIDI.
- `PianoSlotStore`: espelho de compatibilidade usado por módulos antigos.

## Build e testes

O fluxo oficial está em [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml). Ele prepara JDK 17, Android SDK 35, NDK 27, CMake 3.22.1 e as bibliotecas Android do FluidSynth 2.6.4. Também executa os testes unitários antes de empacotar o APK.

## Código legado

A tela principal não usa os antigos módulos Compose `HomeDashboard`, `FaderKnobModule` e `PianoModule`. `PianoModule` está marcado como legado e não administra mais a conexão MIDI. `PianoAudioPlayer` é um fallback de áudio separado destinado somente a esse módulo antigo; não participa do caminho de notas da workstation ativa.

## Validação em aparelho

Compilar e passar nos testes unitários não comprova desempenho ao vivo. Antes de considerar uma versão pronta para palco, execute a lista de testes em [`docs/LIVE_PERFORMANCE_CHECKLIST.md`](docs/LIVE_PERFORMANCE_CHECKLIST.md) com o aparelho, teclado MIDI e interface de áudio reais.
