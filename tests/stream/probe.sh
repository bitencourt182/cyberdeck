#!/usr/bin/env bash
# Builds (cached) and runs the Linux probe: the app's Java classes plus the pinned moonlight-common-c.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd -P)
cache=${CYBERDECK_CACHE:-$HOME/.cache/cyberdeck}; stage=$cache/native-moonlight
jdk=$cache/jdk-17.0.21.1; cp="$cache/jsch-2.28.10.jar:$cache/bcprov-jdk18on-1.87.jar"
core=$stage/src/moonlight-android/app/src/main/jni/moonlight-core/moonlight-common-c
out=$cache/stream-probe
opus=${core%/*}/opus/include; host_opus=${HOST_OPUS:-$cache/host-opus/libopus.so.0}; [[ -f $host_opus ]] || { echo "Missing $host_opus (Debian libopus0)" >&2; exit 1; }
mkdir -p "$out"; exec 9>"$out/.lock"; flock 9
if [[ ! -f $stage/build/host/moonlight/libmoonlight-common-c.so ]]; then
 cmake -S "$stage" -B "$stage/build/host" -G Ninja -DCMAKE_BUILD_TYPE=Release -DMOONLIGHT_SOURCE="$core" >&2
 cmake --build "$stage/build/host" --target moonlight-common-c --parallel 2 >&2
fi
sum=$(cd "$root" && sha256sum native/cyberdeck_stream.c src/app/cyberdeck/*.java tests/stream/*.java tests/stream/probe.sh | sha256sum)
if [[ $(cat "$out/stamp" 2>/dev/null) != "$sum" ]]; then
 rm -rf "$out/classes" "$out/lib"; mkdir "$out/classes" "$out/lib"
 cp "$stage/build/host/moonlight/libmoonlight-common-c.so" "$host_opus" "$out/lib/"
 cc -std=gnu11 -O2 -Wall -Wextra -Werror -shared -fPIC -I"$jdk/include" -I"$jdk/include/linux" -I"$core/src" -I"$opus" \
  -o "$out/lib/libcyberdeck_stream.so" "$root/native/cyberdeck_stream.c" -L"$out/lib" -lmoonlight-common-c -l:libopus.so.0 -lpthread -Wl,--no-undefined -Wl,-rpath,'$ORIGIN'
 s=(); for f in "$root"/src/app/cyberdeck/*.java; do grep -qE '^import (static )?android\.' "$f" || s+=("$f"); done
 "$jdk/bin/javac" -encoding UTF-8 --release 11 -cp "$cp" -d "$out/classes" "${s[@]}" "$root"/tests/stream/{FakeGameStream,StreamProbe}.java
 printf '%s\n' "$sum" >"$out/stamp"
fi
flock -u 9
exec "$jdk/bin/java" -Dfile.encoding=UTF-8 -Dsun.jnu.encoding=UTF-8 -Djdk.util.jar.enableMultiRelease=false -Djava.library.path="$out/lib" -cp "$out/classes:$cp" app.cyberdeck.StreamProbe "$@"
