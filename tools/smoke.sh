#!/usr/bin/env bash
set -euo pipefail
here=$(cd "$(dirname "$0")/.." && pwd -P)
p=$(mktemp -d); trap 'rm -rf -- "$p"' EXIT
mkdir -p "$p/src/example/hello" "$p/assets" "$p/res/values"
printf '%s\n' '<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="example.hello"><uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35"/><application android:label="@string/title"><activity android:name=".Hello" android:exported="true"/></application></manifest>' >"$p/AndroidManifest.xml"
printf '%s\n' '<resources><string name="title">Hello PocketLink</string></resources>' >"$p/res/values/text.xml"
printf '%s\n' 'hello-asset' >"$p/assets/hello.txt"
printf '%s\n' 'package example.hello; public final class Hello extends android.app.Activity { public void onCreate(android.os.Bundle b){ super.onCreate(b); android.widget.TextView t=new android.widget.TextView(this); t.setText(getString(R.string.title)+com.jcraft.jsch.JSch.VERSION); setContentView(t); } }' >"$p/src/example/hello/Hello.java"
"$here/build.sh" "$p" "$p/hello.apk"
python3 - "$p/hello.apk" <<'PY'
import sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as z:
 assert z.testzip() is None and z.read('assets/hello.txt')==b'hello-asset\n'
 dex=b''.join(z.read(n) for n in z.namelist() if n.endswith('.dex'))
 for cl in (b'Lexample/hello/Hello;',b'Lcom/jcraft/jsch/JSch;',b'Lorg/bouncycastle/crypto/signers/Ed25519Signer;'):assert cl in dex,cl
 print('Smoke APK: assets, resources, Activity, JSch and BC dex verified')
PY
