package app.cyberdeck;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import com.jcraft.jsch.ChannelShell;

public final class Probe {
    public static void main(String[] args) throws Exception {
        String mode = args[0];
        Ssh ssh = new Ssh("127.0.0.1", Integer.parseInt(args[1]), "fixture", "fixture-only", args[2]);
        try {
            if (mode.equals("discover")) {
                try { ssh.connect(); }
                catch (Ssh.UntrustedHost e) { if (!e.fingerprint.equals(args[3])) throw new AssertionError("wrong discovered key"); return; }
                throw new AssertionError("untrusted server accepted");
            }
            try { ssh.connect(); } catch (com.jcraft.jsch.JSchChangedHostKeyException e) { if (mode.equals("bad")) return; throw e; }
            if (mode.equals("bad")) throw new AssertionError("pin mismatch accepted");
            if (ssh.exec(StreamPairing.command("0042", "Cyberdeck-Fixture"), 5000) != 0) throw new AssertionError("exec exit 0");
            if (ssh.exec("exit 7", 5000) != 7) throw new AssertionError("exec exit code");
            try { ssh.exec("hang", 700); throw new AssertionError("exec without deadline"); } catch (IOException expected) { }
            ChannelShell ch = ssh.shell(81, 23);
            InputStream in = ch.getInputStream(); OutputStream out = ch.getOutputStream();
            ch.connect(5000); ch.setPtySize(97, 31, 0, 0);
            out.write("hello\n".getBytes(StandardCharsets.UTF_8)); out.flush();
            String line = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).readLine();
            if (!"answer:hello".equals(line)) throw new AssertionError(line);
            int local = ssh.tunnel(Integer.parseInt(args[3]));
            boolean loopbackListener = false;
            for (String table : new String[]{"/proc/net/tcp", "/proc/net/tcp6"}) {
                java.nio.file.Path path = java.nio.file.Paths.get(table);
                if (!java.nio.file.Files.isReadable(path)) continue;
                for (String entry : java.nio.file.Files.readAllLines(path)) {
                    String[] f = entry.trim().split("\\s+");
                    if (f.length < 4 || !"0A".equals(f[3]) || !f[1].endsWith(String.format(":%04X",local))) continue;
                    String addr = f[1].split(":")[0];
                    if (!addr.equals("0100007F") && !addr.equals("0000000000000000FFFF00000100007F"))
                        throw new AssertionError("non-loopback listener: " + f[1]);
                    loopbackListener = true;
                }
            }
            if (!loopbackListener) throw new AssertionError("no Linux loopback listener observed");
            try (Socket s = new Socket("127.0.0.1", local)) {
                s.setSoTimeout(5000); if (s.getInputStream().read() != 'R') throw new AssertionError();
            }
            ssh.close();
            long deadline = System.nanoTime() + 1_000_000_000L;
            for (;;) { // Allow any concurrently exiting PortWatcher accept() to unwind.
                try (Socket ignored = new Socket("127.0.0.1", local)) { }
                catch (ConnectException expected) { break; }
                if (System.nanoTime() > deadline) throw new AssertionError("listener leaked");
                Thread.sleep(20);
            }
        } finally { ssh.close(); }
    }
}
