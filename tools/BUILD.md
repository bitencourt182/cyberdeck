# Compilar o Cyberdeck

Sem Gradle, Android Studio ou instalação global. Precisa de Linux x86-64.

## Requisitos

- Bash, Python 3.9+, coreutils, find, tar, gzip e `flock`.
- Para a parte nativa: Git, CMake, Ninja, GNU Make e Perl.
- Cerca de 5 GB livres (só o NDK extraído ocupa 2,4 GB) e 2 GB de memória.
- Internet na primeira compilação. As seguintes usam o cache.

O cache fica em `~/.cache/cyberdeck`; `CYBERDECK_CACHE` muda o lugar. Se você já compilava com o nome antigo, reaproveite o cache com `mv ~/.cache/pocketlink ~/.cache/cyberdeck`; a variável `POCKETLINK_CACHE` não é mais lida.

## 1. Preparar a parte nativa (uma vez)

Extraia o [Android NDK r29](https://developer.android.com/ndk/downloads) (29.0.14206865) em `~/.cache/cyberdeck/native-rdp/android-ndk-r29`, ou aponte `ANDROID_NDK_ROOT` para ele. O nome da pasta é herança do RDP, que já foi removido.

Depois compile o núcleo do Moonlight. A receita está em `tools/moonlight`:

```sh
mkdir -p ~/.cache/cyberdeck/native-moonlight
cp -r tools/moonlight/. ~/.cache/cyberdeck/native-moonlight/
bash ~/.cache/cyberdeck/native-moonlight/build-stage.sh
```

O script baixa as revisões fixadas em `PINS.txt` e gera `stage-arm64/`, com um `SHA256SUMS` que o `build.sh` confere.

## 2. Gerar o APK

```sh
./build.sh                                     # build/Cyberdeck-debug.apk
./build.sh . "$PWD/build/Cyberdeck-v0.31.apk"  # escolher o nome
```

O `build.sh`:
1. baixa JDK 17, Android API 35, build-tools 35, JSch e Bouncy Castle, todos com SHA-256 fixado;
2. compila recursos, Java (mínimo API 26) e a ponte `native/cyberdeck_stream.c`;
3. confere o alinhamento de 16 KiB das bibliotecas;
4. assina, verifica a assinatura e mostra o SHA-256 do APK.

`tools/smoke.sh` compila um app mínimo para testar só as ferramentas. O uso do SDK e do NDK segue as licenças do Google.

## Assinatura

A chave é criada na primeira compilação em `~/.local/share/pocketlink-signing/debug.p12`, fora do projeto. A pasta mantém o nome antigo para o `build.sh` não criar outra chave por engano. O Android só atualiza o app por cima se a assinatura for a mesma: **sem essa chave não há como lançar atualizações para quem já instalou.** Guarde uma cópia em lugar privado e nunca a coloque no Git, em releases ou em conversas. A senha do arquivo é a padrão de depuração e não protege nada: quem tiver o arquivo pode assinar versões no seu lugar.

Um APK compilado por outra pessoa tem outra assinatura e só instala depois de remover o oficial.

## Versão nova

1. Aumente `versionCode` e `versionName` em `AndroidManifest.xml` e a versão esperada em `tests/test_stream_ui.py`.
2. Rode os testes ([tests/README.md](../tests/README.md)).
3. Gere o APK e atualize o [CHANGELOG.md](../CHANGELOG.md).
4. Publique o código na mesma tag do APK, como pede a GPL-3.0.

## Ícone

`python3 tools/icon.py res` redesenha os arquivos em `res/drawable`, e `python3 tools/icon.py svg arquivo.svg` gera uma prévia.
