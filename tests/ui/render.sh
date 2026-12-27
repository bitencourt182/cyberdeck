#!/usr/bin/env bash
# Renders the real views with the app's own theme, fonts and resources (Robolectric native graphics).
# Needs Maven and its repository in $CYBERDECK_CACHE/ui-render; images are written there.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd -P)
C=${CYBERDECK_CACHE:-$HOME/.cache/cyberdeck}; R=$C/ui-render; P=$R/proj; T=$P/src/test/java/app/cyberdeck
mkdir -p "$T" "$P/src/test/resources/com/android/tools"
cp "$root"/tests/ui/pom.xml "$P/"; cp "$root"/src/app/cyberdeck/*.java "$T/"
cp "$root/tests/ui/DeckRender.java.txt" "$T/RenderTest.java"
for n in ResolutionUi SpeakerUi SplitUi; do cp "$root/tests/ui/$n.java.txt" "$T/$n.java"; done
w=$(mktemp -d); trap 'rm -rf -- "$w"' EXIT
"$C/bt-35/aapt2" compile --dir "$root/res" -o "$w/r.zip"
"$C/bt-35/aapt2" link -I "$C/api-35/android.jar" --manifest "$root/AndroidManifest.xml" --java "$w/gen" -A "$root/assets" "$w/r.zip" -o "$R/res.apk"
cp "$w/gen/app/cyberdeck/R.java" "$T/"
printf 'android_custom_package=app.cyberdeck\nandroid_merged_manifest=%s\nandroid_merged_assets=%s\nandroid_resource_apk=%s\n' \
 "$root/AndroidManifest.xml" "$root/assets" "$R/res.apk" > "$P/src/test/resources/com/android/tools/test_config.properties"
cd "$P"; JAVA_HOME="$C/jdk-17.0.21.1" "$R/apache-maven-3.9.16/bin/mvn" -q -B -o -Dmaven.repo.local="$R/m2" -Dtest='SplitUi,SpeakerUi,ResolutionUi,RenderTest' test
