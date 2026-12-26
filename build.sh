#!/usr/bin/env bash
# Build a verified debug-signed APK without Gradle or global tool installation.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd -P)
project=$(cd "${1:-$here}" && pwd -P)
out=${2:-$project/build/PocketLink-debug.apk}
export POCKETLINK_CACHE=${POCKETLINK_CACHE:-${XDG_CACHE_HOME:-$HOME/.cache}/pocketlink}
python3 "$here/tools/bootstrap.py"
export JAVA_HOME="$POCKETLINK_CACHE/jdk-17.0.21.1" PATH="$POCKETLINK_CACHE/jdk-17.0.21.1/bin:$PATH"
bt="$POCKETLINK_CACHE/bt-35"; android="$POCKETLINK_CACHE/api-35/android.jar"
libs=("$POCKETLINK_CACHE/jsch-2.28.10.jar" "$POCKETLINK_CACHE/bcprov-jdk18on-1.87.jar")
work=$(mktemp -d "$POCKETLINK_CACHE/work.XXXXXXXX"); trap 'rm -rf -- "$work"' EXIT
mkdir "$work/gen" "$work/classes" "$work/dex"; mkdir -p "$(dirname "$out")"
manifest="$project/AndroidManifest.xml"
min=$(python3 - "$manifest" <<'PY'
from xml.etree.ElementTree import parse
import sys
x=parse(sys.argv[1]).find('uses-sdk'); n=int(x.attrib['{http://schemas.android.com/apk/res/android}minSdkVersion']) if x is not None else 1
if n<21: sys.exit('Declare minSdkVersion >=21 for native multidex')
print(n)
PY
)
res=(); assets=(); if [[ -d $project/res ]]; then "$bt/aapt2" compile --dir "$project/res" -o "$work/res.zip"; res+=("$work/res.zip"); fi
if [[ -d $project/assets ]]; then assets+=(-A "$project/assets"); fi
"$bt/aapt2" link -I "$android" --manifest "$manifest" --java "$work/gen" "${assets[@]}" "${res[@]}" -o "$work/base.apk"
mapfile -d '' sources < <(find "$project/src" "$work/gen" -type f -name '*.java' -print0)
javac -encoding UTF-8 -g -source 8 -target 8 -bootclasspath "$bt/core-lambda-stubs.jar:$android" -cp "${libs[0]}:${libs[1]}" -d "$work/classes" "${sources[@]}"
jar cf "$work/app.jar" -C "$work/classes" .
python3 "$here/tools/jar_inputs.py" "$work" "${libs[@]}"
java -Xmx1500m -cp "$bt/lib/d8.jar" com.android.tools.r8.D8 --release --min-api "$min" --lib "$android" --output "$work/dex" "$work/app.jar" "$work/lib0.jar" "$work/lib1.jar"
python3 - "$work" <<'PY'
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import sys
w=Path(sys.argv[1]); dex=sorted((w/'dex').glob('classes*.dex')); assert dex
with ZipFile(w/'base.apk','a') as z:
    for d in dex: z.write(d,d.name)
    for p in (w/'jar-res').rglob('*'):
        if p.is_file():z.write(p,str(p.relative_to(w/'jar-res')),compress_type=ZIP_DEFLATED)

PY
if [[ -f $project/native/pocketlink_stream.c ]]; then
 # Streaming: pinned moonlight-common-c stage (GPL-3.0, OpenSSL inside) plus our JNI bridge. arm64-v8a only.
 stage="$POCKETLINK_CACHE/native-moonlight/stage-arm64"; ndk=${ANDROID_NDK_ROOT:-$POCKETLINK_CACHE/native-rdp/android-ndk-r29}/toolchains/llvm/prebuilt/linux-x86_64/bin
 [[ -f $stage/SHA256SUMS && -x $ndk/clang ]] || { echo "Missing Moonlight stage or NDK r29; see tools/BUILD.md" >&2; exit 1; }
 (cd "$stage" && sha256sum --quiet -c SHA256SUMS)
 # Prebuilt Opus from the pinned Moonlight Android tree; only our bridge links it.
 opus="$POCKETLINK_CACHE/native-moonlight/src/moonlight-android/app/src/main/jni/moonlight-core/opus"
 echo "d6c39b9135017ab76a42e364569f18622e6e3df691ac2d1d9d36ee4a02eb2e13  $opus/arm64-v8a/libopus.a" | sha256sum --quiet -c
 mkdir -p "$work/native/lib/arm64-v8a"; abi="$work/native/lib/arm64-v8a"
 cp "$stage/lib/arm64-v8a/libmoonlight-common-c.so" "$abi/"
 "$ndk/clang" --target=aarch64-linux-android26 -std=gnu11 -O2 -Wall -Wextra -Werror -fPIC -shared -fvisibility=hidden -I"$stage/include" -I"$opus/include" -o "$abi/libpocketlink_stream.so" "$project/native/pocketlink_stream.c" "$opus/arm64-v8a/libopus.a" \
  -L"$abi" -lmoonlight-common-c -llog -lm -Wl,--exclude-libs,ALL -Wl,-soname,libpocketlink_stream.so -Wl,--no-undefined -Wl,-z,max-page-size=16384 -s
 for so in "$abi"/*.so; do "$ndk/llvm-readelf" -lW "$so" | awk '/^ *LOAD/ {n++; if ($NF != "0x4000") bad=1} END {exit (bad || !n)}' || { echo "Not 16 KiB aligned: $so" >&2; exit 1; }; done
 python3 - "$work/base.apk" "$work/native" "$stage" "$project/native/opus-LICENSE.txt" <<'PY'
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED, ZIP_STORED
import sys
apk,native,stage,opus=map(Path,sys.argv[1:])
with ZipFile(apk,'a') as z:
    for p in sorted(native.rglob('*.so')): z.write(p,str(p.relative_to(native)),compress_type=ZIP_STORED) # mapped in place
    z.write(opus,'assets/licenses/streaming/opus.txt',compress_type=ZIP_DEFLATED)
    for p in [*sorted((stage/'licenses').glob('*.txt')),stage/'PINS.txt']: z.write(p,'assets/licenses/streaming/'+p.name,compress_type=ZIP_DEFLATED)
PY
fi
"$bt/zipalign" -P 16 -f 4 "$work/base.apk" "$work/aligned.apk"
keydir="${XDG_DATA_HOME:-$HOME/.local/share}/pocketlink-signing"; keydir=$(realpath -m "$keydir")
case "$keydir/" in "$project/"*|"$here/"*) echo 'Signing directory must be outside source tree' >&2; exit 1;; esac
(umask 077; mkdir -p "$keydir"; chmod 700 "$keydir"; exec 9>"$keydir/.lock"; flock 9; if [[ ! -f $keydir/debug.p12 ]]; then
 keytool -genkeypair -keystore "$keydir/tmp.$$.p12" -storetype PKCS12 -storepass android -alias androiddebugkey -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=PocketLink Local Debug' >/dev/null
 mv "$keydir/tmp.$$.p12" "$keydir/debug.p12"
fi) 
"$bt/apksigner" sign --ks "$keydir/debug.p12" --ks-pass pass:android --ks-key-alias androiddebugkey --v4-signing-enabled false --out "$work/signed.apk" "$work/aligned.apk"
"$bt/apksigner" verify --verbose --print-certs "$work/signed.apk"
"$bt/zipalign" -P 16 -c 4 "$work/signed.apk"
install -m 644 "$work/signed.apk" "$out"; sha256sum "$out"
