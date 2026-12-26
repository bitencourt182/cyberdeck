# VNC viewer

After the pinned SSH tunnel has opened its IPv4 loopback forwarding port, create `new VncView(activity, localPort, password)` on the UI thread and attach it like any other Android view. The app needs the `INTERNET` permission. Pass null or an empty string only for a VNC server configured for None; supplying a password requires classic VNC authentication (first eight Latin-1 bytes). No password is saved. On the UI thread call `viewer.close()` before tearing down the forward or discarding the view. Reconnect by creating a new view. The viewer never opens SSH or contacts a remote address directly.

Viewing is the default. Checking **Control** enables tap-to-left-click, physical keyboard strokes and **Type…** for soft-keyboard text, limited to 1024 UTF-16 units per submission. No clipboard synchronization. The screen fits to the available area. No zoom, drag, right-click, scroll wheel, held keys, mouse cursor overlay, desktop resize, audio, clipboard sharing, automatic reconnect, or on-screen special-key panel. Bell and server clipboard messages are ignored.

RFB 3.3/3.7/3.8, RGB565 true color, continuous zlib or raw. No Tight, Hextile, CopyRect, VeNCrypt or native VNC TLS; only use over the supplied secure forward. Limit 4096 pixels per dimension, 4,194,304 pixels per desktop, 4096 rectangles and twice the maximum desktop pixel count per update. Connect timeout 8 seconds, incomplete-message read inactivity timeout 20 seconds; waiting between updates may idle indefinitely. No throughput guarantee or write deadline; closing the socket cancels pending I/O.

From the project directory, set `ANDROID_JAR` to an installed Android platform jar and run:

```sh
out=$(mktemp -d)
javac -cp "$ANDROID_JAR" -d "$out" src/app/pocket/Vnc*.java tests/Vnc*.java
java -cp "$out" app.pocket.VncProtocolTest
java -cp "$out:$ANDROID_JAR" app.pocket.VncViewTest
```

The first test uses a real TCP loopback server fixture and checks negotiation, a standard DES authentication response, decoded pixel colors, incremental updates, key/click bytes, and close. The second checks the Android integration signature only; neither is an on-device UI or cellular performance test.
