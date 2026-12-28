# Arquitetura

App em Java puro, sem Gradle e sem bibliotecas de interface, com uma ponte nativa em C para o streaming. Uma única `Activity`; as telas são montadas em código.

## Componentes

Tudo em `src/app/cyberdeck/`, salvo indicação.

| Área | Arquivos | Papel |
|---|---|---|
| Telas | `MainActivity` | Favoritos, formulários, temas, resolução e ciclo das conexões |
| Dados | `Favorites`, `SavedPasswords`, `SecretBox`, `StreamStore`, `Resolution` | Favoritos, senhas cifradas, identidade do streaming e tamanho da tela |
| Terminal | `Ssh`, `TerminalView`, `assets/terminal/` | Sessão JSch e xterm.js num WebView sem acesso à rede |
| Streaming | `StreamHost`, `StreamPairing`, `StreamIdentity`, `StreamSession`, `StreamNative`, `StreamException`, `native/cyberdeck_stream.c` | Protocolo GameStream, pareamento e núcleo Moonlight |
| Mídia | `H264Decoder`, `Speaker`, `SoundReport` | Vídeo por MediaCodec, som por AudioTrack e o diagnóstico |
| Controles | `StreamView`, `NotebookDeck`, `ScreenPad`, `DesktopViewport`, `CompactAbnt`, `AbntKeyboard`, `PadCursor`, `StreamInput` | Disposição da tela, teclado, touchpad, gestos e tradução das teclas |
| Visual | `Skin`, `SkinSwatch`, `Plate`, `Chassis`, `Motif`, `res/`, `tools/icon.py` | Temas, formas, enfeites e ícone |

`QwertyLayout` é um layout antigo: o app não o usa mais, só o teste dele.

## Conectar ao desktop

1. **Primeira vez:** o app entra por SSH, gera um PIN e executa `cyberdeck-pair` na VM ao mesmo tempo em que negocia com o Sunshine. O certificado do servidor fica gravado.
2. **Depois:** conecta direto por TLS e confere esse certificado. O SSH não participa.
3. O app cancela a sessão anterior e lança uma nova, porque o Sunshine só executa o ajuste de resolução no lançamento, não na retomada. Os programas não dependem dessa sessão e continuam abertos.
4. O vídeo segue para uma `Surface`. Os controles aparecem depois do primeiro quadro.

## Regras que não podem quebrar

- **Girar a tela não pode recriar a `Activity` nem a `SurfaceView`.** Isso derrubaria a conexão. A rotação só reposiciona as views, e o manifesto declara todas as mudanças de configuração envolvidas.
- **Som nunca encerra a sessão.** Qualquer falha vira silêncio e aparece no diagnóstico.
- **Toda tecla pressionada é solta.** `StreamInput` guarda as que o núcleo recusou e tenta de novo antes de qualquer outro envio.
- **Texto vai como teclas, nunca como evento de texto.** No Linux, o Sunshine digita esses eventos como Ctrl+Shift+U mais Enter, o que executaria comandos num terminal.
- **Um `Drawable` usado em XML precisa de `ConstantState` que crie instâncias novas.** Sem isso todos os botões dividem o mesmo fundo e encolhem juntos.
- **Cores só em `Skin.java`** e nos estilos `Skin_*` e `SkinDialog_*` de `theme.xml`. Os testes cobram contraste e correspondência entre os dois.

## Dados salvos

| Preferências | Conteúdo |
|---|---|
| `favorites-v1` | Nome, endereço, porta, usuário e identidade SSH |
| `encrypted-passwords-v1` | Senhas SSH em AES-GCM |
| `streaming-v1` | Certificado e chave do celular (cifrada) e certificados dos servidores |
| `resolution-v1`, `skin-v1` | Resolução por favorito e tema |

Não mudar, sob pena de perder dados de quem já usa:
- o pacote `app.cyberdeck` e a chave de assinatura;
- os nomes acima e as chaves do Keystore `app.cyberdeck.credentials.aes.v1` e `app.cyberdeck.streaming.aes.v1`;
- os textos `Cyberdeck:v1:SSH` e `Cyberdeck:v1:STREAM:`, que fazem parte da cifra.

## Decisões

| Decisão | Motivo |
|---|---|
| Sunshine e Moonlight no lugar de VNC e RDP | VNC e RDP ficaram lentos para o uso remoto. Foram removidos do app e da VM |
| Pareamento por SSH | Evita digitar PIN e reaproveita uma sessão já verificada |
| H.264 por software | O container não tem GPU |
| 30 quadros, 7 Mbps em 1080 (4 a 16 Mbps conforme o tamanho) | Texto legível sem pesar na rede móvel |
| Tela no formato do celular, com nova resolução ao girar | Aproveita a tela inteira deitado e todo o espaço acima do teclado em pé. O Sunshine só troca de resolução numa sessão nova, então girar reconecta |
| Temas só no app | O desktop remoto fica com a aparência que o dono escolher |
| Debian dentro do celular: cancelado | Foi feito um protótipo separado com PRoot, mas o projeto ficou só com acesso remoto |
