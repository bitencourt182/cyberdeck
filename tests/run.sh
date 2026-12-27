#!/usr/bin/env bash
# Host test suite: no Android device and no live server.
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd -P)
cache=${CYBERDECK_CACHE:-$HOME/.cache/cyberdeck}
export JAVA_HOME="$cache/jdk-17.0.21.1" PATH="$cache/jdk-17.0.21.1/bin:$PATH"
cp="$cache/jsch-2.28.10.jar:$cache/bcprov-jdk18on-1.87.jar"
out=$(mktemp -d); trap 'rm -rf -- "$out"' EXIT
src=()
for f in "$root"/src/app/cyberdeck/*.java; do grep -qE '^import (static )?android\.|android\.(app|view|media)\.' "$f" || src+=("$f"); done
checks=("$root"/tests/*Check.java "$root"/tests/stream/*Check.java)
[[ -e ${checks[-1]} ]] || unset 'checks[-1]'
helpers=("$root"/tests/stream/Fake*.java); [[ -e ${helpers[0]} ]] || helpers=()
javac -encoding UTF-8 --release 11 -Xlint:-options -cp "$cp" -d "$out" "${src[@]}" "${checks[@]}" "${helpers[@]}"
only=${1:-}
for f in "${checks[@]}"; do n=$(basename "$f" .java); [[ -z $only || $n == "$only" ]] || continue
 java -Djdk.util.jar.enableMultiRelease=false -cp "$out:$cp" "app.cyberdeck.$n"; done
[[ -n $only ]] || (cd "$root" && python3 -m unittest discover -s tests -p 'test_*.py')
