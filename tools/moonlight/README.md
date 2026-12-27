# Moonlight native staging for Cyberdeck

Run `bash build-stage.sh` here (Linux x86_64, Git, bash, CMake, Ninja, GNU make, Perl, Python 3, Android NDK r29). The default NDK path reuses the project's existing cached toolchain read-only; `ANDROID_NDK_ROOT` can point to the same revision elsewhere. `JOBS` defaults to 3. All new source, intermediate products and the stage stay here.

`stage-arm64/` contains the stripped `lib/arm64-v8a/libmoonlight-common-c.so`, public `include/Limelight.h`, licenses, exact Git pins, ELF/link verification and `SHA256SUMS`. `src/` contains clean pinned checkouts, including the Moonlight Android reference client, core and recursive ENet/nanors gitlinks, and OpenSSL 4.0.2. The build compiles upstream C source and links a locally built static libcrypto and upstream ENet/nanors. It does not use upstream Android's prebuilt archives, its JNI bridge, or Opus. Crypto is not reimplemented. The pinned OpenSSL version matches the identified Android reference tag; reassess dependency updates before an integrated build intended for distribution.

Host no-network smoke (uses the system host OpenSSL, not the Android archive):

```sh
cmake -S . -B build/host -G Ninja -DCMAKE_BUILD_TYPE=Release \
  -DMOONLIGHT_SOURCE="$PWD/src/moonlight-android/app/src/main/jni/moonlight-core/moonlight-common-c"
cmake --build build/host --parallel 3
build/host/moonlight-smoke
(cd stage-arm64 && sha256sum -c SHA256SUMS)
```

**Scope:** this stage only proves that the library builds, links and passes ELF, 16 KiB alignment, dependency and export checks; the host smoke covers initialization without a server. `build.sh` in the Cyberdeck project consumes `stage-arm64/` and adds the JNI bridge. Pairing, video, sound and input are covered by `tests/stream/` there.
