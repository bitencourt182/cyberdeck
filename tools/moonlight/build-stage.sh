#!/usr/bin/env bash
set -euo pipefail
base=$(cd -- "$(dirname -- "$0")" && pwd)
ndk=${ANDROID_NDK_ROOT:-$HOME/.cache/pocketlink/native-rdp/android-ndk-r29}
ndk=$(realpath -- "$ndk")
llvm="$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin"
android="$base/src/moonlight-android"
openssl="$base/src/openssl"
core_path=app/src/main/jni/moonlight-core/moonlight-common-c
core="$android/$core_path"
ossl_build="$base/build/openssl-arm64"
target="$base/build/android-arm64"
jobs=${JOBS:-3}
mkdir -p "$base/src"
exec 9>"$base/.lock"
flock -x 9

verify_pin() {
    local directory=$1 commit=$2
    [[ $(git -C "$directory" rev-parse HEAD) == "$commit" ]]
    [[ -z $(git -C "$directory" status --porcelain --untracked-files=all --ignore-submodules=none) ]]
}
fetch_pin() {
    local directory=$1 url=$2 tag=$3 commit=$4
    if [[ ! -d "$directory/.git" ]]; then
        git -c advice.detachedHead=false clone --depth 1 --branch "$tag" "$url" "$directory"
    fi
    [[ $(git -C "$directory" remote get-url origin) == "$url" ]]
    [[ $(git -C "$directory" rev-parse HEAD) == "$commit" ]]
}

fetch_pin "$android" https://github.com/moonlight-stream/moonlight-android.git v12.2 b48494cb96bff23d8886c4775cc4f39a1075495d
fetch_pin "$openssl" https://github.com/openssl/openssl.git openssl-4.0.2 f089acdf4bc7ba94a79f4bf6eb7362c3e7d14aa9
# Use Git's gitlinks, not the tips of dependency branches.
git -C "$android" submodule update --init --recursive --depth 1
verify_pin "$android" b48494cb96bff23d8886c4775cc4f39a1075495d
verify_pin "$core" 874ac9548f1bd6f095ef2b435c42cdde460e7821
verify_pin "$core/enet" aca87840b57f045a1f7f9299e4b1b9b8e2a5e2f1
verify_pin "$core/nanors" b1e3c22ca0cdc0bb83e3cd6ed1a2fc77869ed99a
verify_pin "$openssl" f089acdf4bc7ba94a79f4bf6eb7362c3e7d14aa9
[[ $(git -C "$android" submodule status --recursive | wc -l) -eq 3 ]]
[[ $(awk '/^Pkg.Revision / {print $3}' "$ndk/source.properties") == 29.0.14206865 ]]

mkdir -p "$ossl_build"
(
    cd "$ossl_build"
    export ANDROID_NDK_ROOT="$ndk" PATH="$llvm:$PATH"
    "$openssl/Configure" android-arm64 -D__ANDROID_API__=26 no-shared no-tests no-stdio no-engine no-hw
    if ! make -j"$jobs" build_libs > build.log 2>&1; then
        python3 -c 'from pathlib import Path; print("\n".join(Path("build.log").read_text().splitlines()[-25:]))'
        exit 1
    fi
)
cmake -S "$base" -B "$target" -G Ninja \
    -DCMAKE_TOOLCHAIN_FILE="$ndk/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 -DANDROID_STL=none \
    -DCMAKE_BUILD_TYPE=Release -DMOONLIGHT_SOURCE="$core" \
    -DOPENSSL_USE_STATIC_LIBS=ON -DOPENSSL_INCLUDE_DIR="$openssl/include" \
    -DOPENSSL_GENERATED_INCLUDE="$ossl_build/include" \
    -DOPENSSL_CRYPTO_LIBRARY="$ossl_build/libcrypto.a" -DOPENSSL_SSL_LIBRARY="$ossl_build/libssl.a"
cmake --build "$target" --target moonlight-common-c --parallel "$jobs"

stage="$base/stage-arm64"
mkdir -p "$stage/lib/arm64-v8a" "$stage/include" "$stage/licenses"
artifact="$stage/lib/arm64-v8a/libmoonlight-common-c.so"
"$llvm/llvm-strip" --strip-unneeded -o "$artifact" "$target/moonlight/libmoonlight-common-c.so"
install -m644 "$core/src/Limelight.h" "$stage/include/"
install -m644 "$android/LICENSE.txt" "$stage/licenses/moonlight-android.txt"
install -m644 "$core/LICENSE.txt" "$stage/licenses/moonlight-common-c.txt"
install -m644 "$core/enet/LICENSE" "$stage/licenses/enet.txt"
install -m644 "$core/nanors/LICENSE" "$stage/licenses/nanors.txt"
install -m644 "$openssl/LICENSE.txt" "$stage/licenses/openssl.txt"
{
    printf 'Moonlight Android v12.2 %s\n' "$(git -C "$android" rev-parse HEAD)"
    git -C "$android" submodule status --recursive
    printf 'OpenSSL 4.0.2 %s\nNDK r29 29.0.14206865\nAndroid API 26 arm64-v8a\n' "$(git -C "$openssl" rev-parse HEAD)"
} > "$stage/PINS.txt"
python3 "$base/verify-elf.py" "$llvm/llvm-readelf" "$artifact" | tee "$stage/ELF-CHECK.txt"
# Verify an external Android consumer links using only the staged .so and header.
"$llvm/aarch64-linux-android26-clang" -Wall -Wextra -Werror -Wl,-z,max-page-size=16384 \
    -I"$stage/include" "$base/smoke.c" -L"$stage/lib/arm64-v8a" -lmoonlight-common-c \
    -o "$target/moonlight-smoke-stage"
"$llvm/llvm-readelf" -dW "$target/moonlight-smoke-stage" | awk '
    /\(NEEDED\).*\[libmoonlight-common-c.so\]/ { found=1 }
    END { if (found) print "PASS: Android smoke consumer linked against the staged library (not run on Android)"; else exit 1 }
' | tee -a "$stage/ELF-CHECK.txt"
(
    cd "$stage"
    sha256sum PINS.txt ELF-CHECK.txt include/Limelight.h lib/arm64-v8a/libmoonlight-common-c.so licenses/*.txt > SHA256SUMS
    sha256sum --check SHA256SUMS
)
