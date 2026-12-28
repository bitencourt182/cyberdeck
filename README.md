# Cyberdeck

App Android para usar uma máquina Linux pelo celular: **terminal SSH** e **desktop remoto**, com teclado ABNT2, touchpad e visual de cyberdeck. Interface em português, sem conta, sem anúncios e sem servidor de terceiros.

**Quem usa a v0.31 ou anterior:** a v0.32 muda o pacote Android para `app.cyberdeck` e o Android a instala como outro app. Refaça os favoritos, as senhas e o pareamento nela e depois remova o antigo. A máquina Linux também precisa ser migrada: veja [docs/VM.md](docs/VM.md#migrar-uma-instalação-antiga).

## Requisitos

- Android 8.0 ou mais novo. O desktop remoto exige um aparelho arm64, que é o caso de quase todos os atuais.
- Uma máquina Linux com SSH e login por **senha**. O app não importa chaves SSH.
- Um caminho de rede até ela: o mesmo Wi-Fi ou uma VPN como o NetBird. Não abra portas no roteador.
- Para o desktop remoto, a máquina precisa do Sunshine e dos scripts deste projeto. Veja a [lista completa do que ela precisa ter](docs/VM.md#o-que-a-máquina-precisa-ter).

## Instalar e atualizar

No [Obtainium](https://github.com/ImranR98/Obtainium), adicione `https://github.com/bitencourt182/cyberdeck`. Também dá para baixar o APK em [Releases](https://github.com/bitencourt182/cyberdeck/releases/latest).

**Da v0.32 para a v0.33** a chave de assinatura mudou: desinstale a v0.32 antes e refaça favoritos, senhas e pareamento.

Fora essas duas mudanças, atualize sempre **por cima**. Desinstalar apaga favoritos, senhas, pareamento e tema.

## Primeira conexão

1. Toque em **Nova conexão** e informe nome, endereço da máquina e usuário SSH. A porta fica em **Configurações avançadas**.
2. Abra o favorito e escolha **Terminal SSH** ou **Desktop**.
3. No primeiro acesso, confira o endereço e toque em **Confiar e conectar**, de preferência numa rede confiável. A senha só é enviada depois dessa confirmação.
4. Marque **Salvar senha SSH neste celular** se não quiser digitá-la de novo.

Na primeira vez, o desktop também pede a senha SSH para se parear sozinho com a máquina. Depois disso ele conecta direto, sem senha e sem PIN.

## Terminal SSH

Usa o teclado do Android, com uma fileira extra: Esc, Tab, Ctrl-C, Ctrl-D, Ctrl-Z, Ctrl-L e setas. Para retomar o trabalho depois de uma queda, use `tmux new -A -s viagem` na máquina.

## Desktop remoto

Em pé, a tela da VM ocupa o celular inteiro. Deitado, ela fica à esquerda, com o teclado à direita. Ao virar o celular, a resolução muda e o vídeo pausa por um instante; os programas continuam abertos. A rotação funciona mesmo com a trava do Android ligada.

A própria tela é o touchpad, nos dois modos:

| Ação | Gesto na tela |
|---|---|
| Mover o ponteiro | deslizar um dedo |
| Botão esquerdo | toque |
| Botão direito | toque longo |
| Rolar | dois dedos para cima ou para baixo |

**Teclado:**
- Aparece com o celular deitado e segue a ordem do ABNT2, com números e acentos à vista. Toque no acento e depois na letra: `~` e `a` dão `ã`; `Shift` e `6` dão o trema. Os outros símbolos, Home e End ficam em `#+=`.
- `Shift`, `Ctrl` e `Super` valem para a próxima tecla. Exemplo: `Super` e depois `Enter`.
- Segurar `Super` envia a tecla sozinha.

**Resolução:** cada favorito tem a sua, medida no lado menor do celular: 720, 1080 (padrão), 1440 ou um valor de 480 a 2160. O outro lado acompanha o formato da tela. Quanto maior, menores as letras. Vale na próxima conexão e não fecha os programas abertos.

**Som:** sai pelo volume de mídia do Android.

**Ao sair do app**, o streaming é encerrado, mas os programas continuam abertos na máquina.

## Temas

O botão **Tema**, na tela inicial, troca as cores do app inteiro: Grafite (padrão), Fósforo, Brasa, Campanha, Oitentista, Neon, Tokyo Night e All Black. O desktop remoto não é alterado.

## Segurança

- Senhas são salvas só se você pedir, cifradas com uma chave do Android Keystore e presas àquele favorito e endereço. O backup do Android fica desligado.
- A identidade do servidor SSH e a do streaming são gravadas no primeiro uso. Se mudarem, o app **bloqueia** a conexão.
- A única permissão pedida é acesso à internet.

## Problemas comuns

| O que aparece | O que fazer |
|---|---|
| Não conecta | Confira se a VPN está ativa e se a máquina está ligada. |
| "A identidade do servidor mudou" | Se você reinstalou a máquina, exclua e recrie o favorito. Se não, investigue antes de conectar. |
| Conexão de streaming bloqueada por identidade | Confira a máquina e use **Esquecer pareamento do streaming**. |
| "O auxiliar cyberdeck-pair não está instalado na VM" | Siga [docs/VM.md](docs/VM.md). |
| Ç, til ou circunflexo não saem | O mapa ABNT2 não foi aplicado antes do Sunshine. Veja [docs/VM.md](docs/VM.md#teclado-abnt2). |
| Sem som | Veja **Som da última sessão**, abaixo dos favoritos, depois de encerrar o desktop. |

O que a frase do som significa:

| Som da última sessão | Onde está o problema |
|---|---|
| a VM não enviou nada / não iniciou no celular | Áudio desligado no Sunshine |
| chegou só silêncio da VM | O programa não está usando a saída `cyberdeck`; reabra-o |
| o celular recusou a saída / o celular não tocou | Android |
| tocou, mas o volume de mídia está no zero | Volume de mídia |
| tocou X de Y s | O som foi reproduzido |

## Limites conhecidos

- Não dá para arrastar segurando o botão esquerdo, então selecionar texto e mover janelas depende do teclado.
- O login SSH é só por senha.
- Vídeo em H.264 a 30 quadros por segundo.
- O terminal SSH não tem o teclado próprio do desktop.

## Documentação

| Documento | Conteúdo |
|---|---|
| [docs/VM.md](docs/VM.md) | Preparar e manter a máquina Linux |
| [docs/ARQUITETURA.md](docs/ARQUITETURA.md) | Como o app funciona por dentro e por quê |
| [CHANGELOG.md](CHANGELOG.md) | O que mudou em cada versão |
| [tools/BUILD.md](tools/BUILD.md) | Compilar o APK |
| [tests/README.md](tests/README.md) | Rodar os testes |

## Código e licença

Código, documentação e APKs ficam neste repositório. Cada APK publicado desde a v0.15 tem o código correspondente na tag de mesmo nome. As versões até a v0.13 são anteriores à publicação do código, e suas tags só marcam os APKs.

O app incorpora o moonlight-common-c e é distribuído sob a **GPL-3.0** (arquivo [LICENSE](LICENSE)). Quem redistribuir o APK precisa oferecer o código correspondente. As licenças dos componentes incluídos vão dentro do APK, em `assets/`.
