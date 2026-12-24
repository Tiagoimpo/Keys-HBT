# KEYS HBT — Motor de áudio e biblioteca SoundFont

## Implementação atual

- A saída principal Android usa Oboe em modo de baixa latência.
- O sintetizador nativo usa as bibliotecas oficiais FluidSynth 2.6.4.
- Uma instância FluidSynth contém oito canais MIDI, um por PART do Stage. Cada PART pode carregar um SF2 e selecionar seu próprio banco/programa.
- Oboe negocia a taxa real de saída. Se ela diferir da taxa atual do FluidSynth, o motor recria o sintetizador nessa taxa antes de iniciar o stream. Os SoundFonts e presets atribuídos são restaurados nessa recriação.
- O callback trata o formato efetivamente negociado e mistura a saída estéreo para o dispositivo.
- Eventos Note On, Note Off, All Notes Off, sustain e pitch bend são colocados em uma fila limitada e processados pelo callback. O callback não depende de cada evento MIDI adquirir o mutex do sintetizador.
- O mapa de notas ativas tem capacidade fixa por PART/nota, evitando alocação dinâmica para registrar a propriedade de notas durante o callback.
- Note Off é sempre enviado ao FluidSynth. O sustain é controlado por CC64 do próprio sintetizador.
- A recuperação do stream Oboe é feita por worker separado, com tentativas limitadas e cancelamento quando o usuário troca ou encerra a saída.
- Volume, pan, mute/solo e parâmetros de PART são armazenados atomicamente e aplicados em limites de bloco.
- O caminho ativo da workstation usa um único stream Oboe. O antigo `PianoAudioPlayer` baseado em AudioTrack permanece apenas para o módulo Compose legado e não é usado para tocar notas na tela principal.
- Master EQ e limiter permanecem no caminho nativo. EQ individual por PART não está implementado no motor atual e não deve ser apresentado como funcional.
- O CI baixa o pacote Android FluidSynth 2.6.4 e empacota as bibliotecas para `arm64-v8a` e `armeabi-v7a`.
- Os avisos de licença do FluidSynth LGPL-2.1 e dependências de terceiros são incluídos no APK.

## Biblioteca SoundFont

- Importação por seletor de documentos Android para a pasta privada `files/sound_library`.
- Importações e downloads são escritos primeiro em arquivo temporário, validados e renomeados ao final.
- Arquivos com o mesmo nome recebem nome alternativo; a importação não deve sobrescrever um SF2 existente.
- A validação verifica extensão, tamanho e cabeçalho RIFF/SFBK. Isso não substitui o teste de carregamento real pelo FluidSynth.
- O catálogo oferece sons CC0 e mantém favoritos e associações por PART.
- As atribuições por PART são restauradas quando o Stage inicia.

## Testes ainda necessários em hardware

1. Confirmar som real no aparelho após instalar, reiniciar o processo e restaurar as oito PARTs.
2. Testar saídas USB, fone com fio e alto-falante; não usar Bluetooth como referência de latência de palco.
3. Verificar taxas negociadas de 44,1 kHz e 48 kHz (e outras que o dispositivo oferecer) e buffers 128/256/512.
4. Medir latência real por loopback externo; o valor estimado pelo tamanho do buffer não é uma medição física.
5. Testar teclado MIDI USB/OTG: canais, velocity, Note On/Off, sustain, pitch bend, CC, aprendizado por nota, desconexão e reconexão.
6. Testar oito SoundFonts simultâneos, bancos grandes, polifonia alta, memória, CPU, aquecimento e execução contínua.
7. Testar SF2 corrompido, truncado, duplicado, importação interrompida, download interrompido, armazenamento baixo e reinício do app.
8. Confirmar recuperação após desconectar a interface de áudio durante a execução e reconectá-la.
9. Verificar instalação/atualização com assinatura idêntica, SHA-256, package ID e versionCode corretos.
10. Validar em Android com páginas de memória de 16 KB; o workflow verifica alinhamento ELF e ZIP, mas o teste de inicialização no aparelho continua necessário.
11. Concluir revisão de licenças e obrigações de redistribuição antes de distribuição comercial.

## Critério de liberação

Build verde e testes unitários não bastam para declarar o aplicativo pronto para palco. A liberação depende dos testes de áudio/MIDI em aparelho físico, com o controlador e a interface que serão usados ao vivo.
