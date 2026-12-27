package app.cyberdeck;

import com.jcraft.jsch.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;

/** One-shot password SSH session. Unknown keys are returned to the UI without starting authentication. */
public final class Ssh {
    static final int TIMEOUT = 15000;
    private final String host, user;
    private final int port;
    private final byte[] pin;
    public static final class UntrustedHost extends Exception {
        public final String fingerprint;
        UntrustedHost(String fingerprint) { super("Servidor SSH novo"); this.fingerprint = fingerprint; }
    }
    private byte[] password;
    private Session session;
    private boolean closed, started, connected;

    public Ssh(String host, int port, String user, String pass, String fingerprint) {
        if (host == null || host.isEmpty() || user == null || user.isEmpty() || pass == null)
            throw new IllegalArgumentException("SSH host, user and password required");
        checkPort(port);
        if (fingerprint != null && !fingerprint.isEmpty() && !fingerprint.matches("SHA256:[A-Za-z0-9+/]{43}"))
            throw new IllegalArgumentException("Use the SHA256: fingerprint from the trusted server console");
        pin = fingerprint == null || fingerprint.isEmpty() ? null : Base64.getDecoder().decode(fingerprint.substring(7));
        if (pin != null && !Base64.getEncoder().withoutPadding().encodeToString(pin).equals(fingerprint.substring(7)))
            throw new IllegalArgumentException("Noncanonical fingerprint");
        this.host = host; this.port = port; this.user = user;
        password = pass.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }
    private static void checkPort(int p) {
        if (p < 1 || p > 65535) throw new IllegalArgumentException("Port must be 1–65535");
    }
    /** Call off the main thread. Create a new Ssh for each attempt. */
    public void connect() throws Exception {
        Session s;
        PinnedKey keys = new PinnedKey(pin);
        synchronized (this) {
            if (closed || started) throw new IllegalStateException("Session already used");
            started = true;
            JSch j = new JSch(); j.setHostKeyRepository(keys);
            s = j.getSession(user, host, port); session = s;
            s.setConfig("StrictHostKeyChecking", "yes");
            s.setConfig("PreferredAuthentications", "password");
            // Pin the negotiated key: prefer Ed25519, then ECDSA P-256, then RSA/SHA-2.
            s.setConfig("server_host_key", "ssh-ed25519,ecdsa-sha2-nistp256,rsa-sha2-512,rsa-sha2-256");
            // Android builds package the base (Java 8) JSch and BC lightweight implementations.
            s.setConfig("MaxAuthTries", "1");
            s.setPassword(password.clone()); Arrays.fill(password, (byte)0); password = null;
        }
        try {
            s.setServerAliveInterval(30000); s.setServerAliveCountMax(3);
            s.connect(TIMEOUT);
            synchronized (this) {
                if (closed) throw new IllegalStateException("Session closed");
                connected = true;
            }
        } catch (Exception e) {
            s.disconnect(); close();
            if (e instanceof JSchChangedHostKeyException && pin == null && keys.observed != null)
                throw new UntrustedHost(keys.observed);
            throw e;
        }
    }
    private synchronized Session active() {
        if (!isOpen()) throw new IllegalStateException("SSH disconnected");
        return session;
    }
    synchronized boolean isOpen() { return !closed && connected && session.isConnected(); }
    ChannelShell shell(int cols, int rows) throws Exception {
        ChannelShell c = (ChannelShell) active().openChannel("shell");
        c.setPty(true); c.setPtyType("xterm-256color", cols, rows, 0, 0); return c;
    }
    /** Runs one command, discards its output and returns the exit status. Callers must validate every argument. */
    int exec(String command, int timeoutMs) throws Exception {
        long end = System.nanoTime() + timeoutMs * 1_000_000L;
        ChannelExec c = (ChannelExec) active().openChannel("exec");
        java.io.OutputStream discard = new java.io.OutputStream() {
            @Override public void write(int b) { }
            @Override public void write(byte[] b, int off, int len) { }
        };
        try {
            c.setCommand(command); c.setInputStream(null); c.setOutputStream(discard); c.setErrStream(discard);
            c.connect(Math.min(timeoutMs, TIMEOUT));
            while (!c.isClosed()) {
                if (!isOpen()) throw new java.io.IOException("SSH disconnected");
                if (System.nanoTime() > end) throw new java.io.IOException("Remote command timed out");
                Thread.sleep(25);
            }
            if (c.getExitStatus() < 0) throw new java.io.IOException("Remote command ended without a status");
            return c.getExitStatus();
        } finally { c.disconnect(); }
    }
    /** Local ephemeral loopback port forwarding to IPv4 loopback on the authenticated host. */
    public int tunnel(int remotePort) throws Exception {
        checkPort(remotePort);
        Session s = active();
        int p = s.setPortForwardingL("127.0.0.1", 0, "127.0.0.1", remotePort, null, TIMEOUT);
        if (!isOpen()) { try { s.delPortForwardingL("127.0.0.1", p); } catch (Exception ignored) { }
            throw new IllegalStateException("SSH disconnected"); }
        return p;
    }
    /** Idempotent. Also closes all shell channels and loopback forwarding listeners. */
    public void close() {
        Session s;
        synchronized (this) {
            closed = true; connected = false; s = session; session = null;
            if (password != null) { Arrays.fill(password, (byte)0); password = null; }
        }
        if (s != null) s.disconnect();
    }
    private static final class PinnedKey implements HostKeyRepository {
        final byte[] wanted;
        String observed;
        PinnedKey(byte[] wanted) { this.wanted = wanted; }
        public int check(String host, byte[] key) {
            try {
                byte[] digest = MessageDigest.getInstance("SHA-256").digest(key);
                if (wanted == null) {
                    observed = "SHA256:" + Base64.getEncoder().withoutPadding().encodeToString(digest);
                    return CHANGED;
                }
                return MessageDigest.isEqual(wanted, digest) ? OK : CHANGED;
            }
            catch (NoSuchAlgorithmException impossible) { return CHANGED; }
        }
        public String getKnownHostsRepositoryID() { return "Trusted console SHA256 pin"; }
        public HostKey[] getHostKey() { return new HostKey[0]; }
        public HostKey[] getHostKey(String h, String t) { return getHostKey(); }
        public void add(HostKey k, UserInfo ui) { throw new UnsupportedOperationException(); }
        public void remove(String h, String t) { throw new UnsupportedOperationException(); }
        public void remove(String h, String t, byte[] k) { throw new UnsupportedOperationException(); }
    }
}
