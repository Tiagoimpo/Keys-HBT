# Checklist de validação — KEYS HBT ao vivo

Este roteiro deve ser executado em aparelho físico. CI não substitui esses testes.

## Preparação

- [ ] Instalar o APK da branch de teste.
- [ ] Reiniciar o aplicativo e confirmar que a biblioteca SF2 abre e restaura as atribuições.
- [ ] Conectar teclado MIDI por USB/OTG.
- [ ] Conectar interface de áudio USB ou fone com fio.
- [ ] Evitar Bluetooth para avaliar latência de palco.
- [ ] Carregar timbres em PART 1–8 e confirmar o nome/preset exibido em cada uma.

## Áudio

- [ ] Tocar notas no teclado virtual e no controlador MIDI.
- [ ] Tocar acordes e polifonia alta por pelo menos 10 minutos.
- [ ] Confirmar ausência de notas presas após soltar teclas.
- [ ] Testar pedal sustain, inclusive segurando notas enquanto troca de PART.
- [ ] Testar pitch bend e retorno ao centro.
- [ ] Alterar volume, pan, mute, solo, cutoff, resonance, attack e release durante a execução.
- [ ] Trocar presets e SoundFonts; observar se há silêncio, estalos ou travamentos.
- [ ] Trocar a saída de áudio durante a execução e verificar recuperação.
- [ ] Desconectar e reconectar a interface; verificar se o áudio volta sem reiniciar o app.
- [ ] Registrar taxa de amostragem real, buffer, latência medida, CPU e memória.

## MIDI

- [ ] Note On/Off em diferentes canais MIDI.
- [ ] Velocity baixa, média e alta.
- [ ] CC64 sustain pressionado/solto.
- [ ] Pitch bend mínimo, centro e máximo.
- [ ] Aprender um CC para fader e confirmar faixa completa.
- [ ] Aprender um CC para knob.
- [ ] Aprender uma nota MIDI para ação.
- [ ] Confirmar que uma nota mapeada não dispara também uma nota musical.
- [ ] Testar slot next/previous, panic e mute/solo.
- [ ] Desconectar o controlador com notas pressionadas; confirmar All Notes Off.
- [ ] Reconectar o controlador e repetir os testes.

## SoundFonts e persistência

- [ ] Importar SF2 válido.
- [ ] Importar outro arquivo com o mesmo nome; confirmar que o primeiro não é sobrescrito.
- [ ] Tentar SF2 truncado/corrompido.
- [ ] Interromper um download e confirmar que arquivo parcial não entra no catálogo.
- [ ] Fechar o app à força e confirmar restauração das oito PARTs, presets, favoritos e mapeamentos.

## Atualizador

- [ ] Encontrar uma Release mais recente.
- [ ] Baixar APK com digest correto.
- [ ] Confirmar rejeição de digest incorreto.
- [ ] Confirmar rejeição de package ID, versionCode ou assinatura incompatível.
- [ ] Instalar atualização assinada pela mesma chave da versão atual.

## Aprovação para palco

Só aprovar depois de repetir os testes críticos com o mesmo aparelho, controlador, interface, cabos e SoundFonts que serão usados no evento. Registrar qualquer dropout, nota presa, falha de reconexão, pico de CPU ou aumento anormal de memória.
