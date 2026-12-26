# Build PocketLink without Gradle

On x86-64 GNU/Linux, run `./build.sh` in the project directory. The default output is `build/PocketLink-debug.apk`. For a different source tree/output: `./build.sh /absolute/project /absolute/output.apk`. Run `./tools/smoke.sh` to build and inspect a temporary Hello Activity with a generated resource, asset, JSch and Bouncy Castle. Neither test installs an APK or contacts an SSH/VNC server.

Requirements: Bash, Python 3.9+, GNU coreutils, find, tar/gzip, util-linux/flock, working HTTPS/CA certificates on first build, about 1.5 GiB free disk and 2 GiB available memory. No root, system Java, Android Studio, Gradle or global SDK changes required. The bootstrap downloads SHA-256-pinned Azul Zulu JDK 17.0.21.1, Google Android platform API 35 and build tools 35.0.0, mwiede JSch 2.28.10 and Bouncy Castle bcprov-jdk18on 1.87. Use of the SDK is subject to Google's Android SDK license. Subsequent builds use the cache offline. `POCKETLINK_CACHE` overrides `${XDG_CACHE_HOME:-$HOME/.cache}/pocketlink`.

The build uses javac's Android platform boot classpath and Google lambda stubs, AAPT2, D8, zipalign and apksigner. D8 receives the Java 8 base classes of both multi-release dependencies; notices and runtime data are packaged separately. The manifest controls min/target SDK. Keep the minimum at least 21 for native multidex; PocketLink currently requires API 26 or newer. After signing, the script checks signature and zip alignment and prints the SHA-256 digest.

## Streaming native code

When `native/pocketlink_stream.c` exists, `build.sh` checks `$POCKETLINK_CACHE/native-moonlight/stage-arm64` against its `SHA256SUMS`, compiles the JNI bridge with NDK r29 (`$POCKETLINK_CACHE/native-rdp/android-ndk-r29`, or `ANDROID_NDK_ROOT`), stores both libraries uncompressed with 16 KiB alignment, and adds the licences and source pins. If the stage is missing, run `build-stage.sh` in `native-moonlight`. The APK carries `arm64-v8a` only. Host tests: `tests/run.sh`; probe and end-to-end: `tests/stream/README.md`.

## Android RDP native build

`tools/build-rdp-native.sh --deps-only` builds the pinned FreeRDP 3.35.0 and OpenSSL 4.0.1 Android dependencies without the JNI adapter. It prints the link/include prefix and stages stripped dependency libraries under `$POCKETLINK_CACHE/native-rdp/dist-deps/lib/arm64-v8a`. After `native/pocketlink_rdp.c` is present, run `tools/build-rdp-native.sh` to build the complete JNI bundle in `$POCKETLINK_CACHE/native-rdp/dist`, or `./build.sh` to build and package it automatically. The APK includes the dependency licenses. Native artifacts and tool downloads stay out of git.

Native dependencies add CMake, Ninja, GNU Make, Perl, curl and unzip. Allow at least 4 GiB additional free disk on a cold cache. The default cross-build is Android API 26, `arm64-v8a`, with two compile jobs (`POCKETLINK_NATIVE_JOBS`). To also request an `x86_64` build set `POCKETLINK_RDP_ABIS='arm64-v8a x86_64'`. The staging tool checks ELF architecture, SONAMEs, the dependency closure, JNI exports, and 16 KiB load alignment; `build.sh` checks APK ZIP alignment and the signature. A runtime test on the device is still required.

The local debug keystore is `${XDG_DATA_HOME:-$HOME/.local/share}/pocketlink-signing/debug.p12`, outside the project, restricted to the building user. Never include it in archives, git, or releases. Keep the same private debug key to update a sideloaded install; use your own managed release signing for distribution. The signing password is the conventional public debug password and is not a security boundary. This is a debug **signature**, not a manifest change enabling the Android debugger. A successful APK build does not establish that SSH, VNC, terminal input, or UI works on a device.
