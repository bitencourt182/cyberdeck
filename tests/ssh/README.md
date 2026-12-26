# SSH / terminal module

`app.pocket.Ssh(String host, int port, String user, String pass, String fingerprint)` is single-use. Call `void connect() throws Exception` on a worker. Only after successful authentication construct `new app.pocket.TerminalView(Activity, Ssh)` on the UI thread; keep this `FrameLayout` instance when switching between SSH and VNC. `int tunnel(int remotePort) throws Exception` returns a local ephemeral port. Invoke it on a worker and connect the VNC client to `127.0.0.1:<returned port>`. Idempotent `void close()` releases the SSH transport, channels and listeners; call it on disconnect or Activity destruction. Do not save the password in instance state or logs.

O cliente aceita uma impressão SHA256 conhecida ou, quando ausente, reporta a chave observada via `Ssh.UntrustedHost` sem autenticar. Após confirmação explícita, a interface salva a chave no favorito e inicia uma nova conexão com verificação estrita. A preferência de chaves é Ed25519, ECDSA P-256 e RSA/SHA-2. Uma chave diferente da salva falha antes da autenticação. O encaminhamento usa loopback nas duas pontas; mantenha a autenticação VNC ativa.

Build: `tools/bootstrap.py` supplies SHA-pinned mwiede JSch 2.28.10 and Bouncy Castle 1.87; the Android build must retain base Java 8 class implementations and reflectively loaded crypto classes. Bundle `assets/terminal/` in full (xterm 6.0.0, fit 0.11.0 and their licenses). JavaScript and styles are loaded only from allowlisted assets; remote PTY data enters the emulator as bytes, not HTML/JavaScript. Use a current Android System WebView.

Host verification (Linux with JDK, Python venv; no homelab, credentials or sshd required):

```
python3 tools/bootstrap.py
python -m pip install asyncssh==2.25.0 playwright==1.66.1
for k in ssh-ed25519 ecdsa-sha2-nistp256 ssh-rsa; do POCKET_TEST_KEY=$k python tests/ssh/protocol.py || exit 1; done
python -m playwright install chromium
python tests/ssh/terminal_ui.py
```

Alternatively set `CHROME_PATH` to a Chromium executable. The protocol fixture generates a fresh key and expects zero authentication attempts for a wrong pin. It checks PTY allocation, window change, interactive input/output, direct-tcpip destination, OS-observed listener binding and teardown. The UI test uses actual Chromium and bundled xterm with a substituted native bridge: it does not replace a physical Android/WebView, soft keyboard and lifecycle test.
