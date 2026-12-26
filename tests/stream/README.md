# Streaming: tests and Linux probe

Para a visão geral dos testes, veja [../README.md](../README.md). Para instalar o servidor, veja [../../docs/VM.md](../../docs/VM.md).

`tests/run.sh` runs every host test (Java checks and Python source contracts); `tests/run.sh StreamPairCheck` runs one. No live server or Android device is used.

## Probe

`probe.sh` runs the app's own pairing, session and input classes, the same JNI source and the same pinned moonlight-common-c on Linux x86_64. First use builds into `~/.cache/pocketlink/stream-probe`. It needs a C compiler, OpenSSL headers, CMake and Ninja.

The probe has its own identity in `--state` (0700). Its private key is not wrapped as on Android, so delete the directory and remove the `PocketLink-Probe-xxxx` client in Sunshine when done.

Pairing through SSH from a host that already has key access to the VM (the probe only passes digits and `[A-Za-z0-9_-]`):

    printf '%s\n' '#!/bin/sh' 'exec ssh USER@192.0.2.10 "\$HOME/.local/bin/pocketlink-pair $1 $2"' > /root/pl-approve && chmod 700 /root/pl-approve
    tests/stream/probe.sh pair --host 192.0.2.10 --state /root/pl-probe --approver /root/pl-approve

Or through the app's own SSH class (password from the environment, host key pinned):

    POCKETLINK_SSH_PASSWORD=... tests/stream/probe.sh pair --host 192.0.2.10 --state /root/pl-probe --ssh-user USER --ssh-pin SHA256:...

Stream for 10 s, save the video, then move, click and type **into whatever has focus on the VM**:

    tests/stream/probe.sh stream --host 192.0.2.10 --state /root/pl-probe --seconds 10 --out /root/pl.h264 \
      --do move:40,25 --do click:1 --do key:a --do 'type:ação Ç ê ü'
    ffprobe -v error -count_frames -show_entries stream=codec_name,width,height,nb_read_frames -of default=nw=1 /root/pl.h264
    ffmpeg -v error -y -i /root/pl.h264 -update 1 /root/pl-last.png

Actions: `move:DX,DY`, `click:1|2|4` (left, middle, right), `key:[ctrl+][shift+][super+]KEY` (a character, `Return`, `Super`, `F5`, `Left`…), `type:TEXT` (key events, as the app does), `utf8:TEXT` (GameStream text events, for comparison), `wait:MS`. Other commands: `info`, and `quit`, which ends the running app on the host. Exit codes: 0 ok, 2 usage, 3 failure with its kind in the JSON. `POCKETLINK_STREAM_LOG=1` prints the core log.

**Do not test `utf8:` in a shell you care about.** Sunshine 2026.914 on Linux types text events as Ctrl+Shift+U, the hexadecimal code and *Enter*. In xterm `ç` arrives as `^U e7 ^M`: it clears the line and submits garbage. The app never sends them.

## ABNT2 on the VM

With no uinput, Sunshine falls back to XTest, which resolves each GameStream key code to a keysym and then to a key of the VM's layout. With `br`, acute, grave and diaeresis are reachable, but no code reaches the Ç and ~/^ keys, nor the AltGr symbols. Run `tools/guest-abnt2.sh` in the X session **before Sunshine starts**: it selects `br` and gives those keys the aliases F13 to F18. Without it, Ç, ã, õ, â, ê, ô, ~, ^, ª, º, °, §, £, ¢ and ¬ do nothing; everything else works. Programs also need a UTF-8 locale to compose dead keys.

## End to end against a disposable Sunshine

`FIXTURE=DIR tests/stream/e2e-fixture.sh [--do ...]` starts Xvfb 1080×1080, xterm, xev and the official Sunshine AppImage in a network namespace that has only loopback, pairs, streams, resumes and quits. `DIR/out` keeps the video, the typed text and the X events. `SSH_PYTHON` (a Python with asyncssh) pairs through `Ssh.java`; `KILL_SERVER=1` kills the server mid-stream; `NO_ALIASES=1` skips the guest aliases.

Audio: `--pcm FILE` on `stream` saves the received sound as 16-bit little-endian stereo PCM. The probe needs `libopus.so.0` (Debian `libopus0`) in `$POCKETLINK_CACHE/host-opus/` or `HOST_OPUS`. The guest gets its virtual sound card from `tools/guest/setup-audio.sh`.
