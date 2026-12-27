package app.cyberdeck;

import android.app.Activity;
import android.content.res.AssetManager;
import android.webkit.*;
import android.widget.FrameLayout;
import com.jcraft.jsch.ChannelShell;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/** Construct on UI thread AFTER Ssh.connect(). Keep the instance across tab switches. */
public final class TerminalView extends FrameLayout {
    private static final String BASE = "https://cyberdeck.invalid/";
    public TerminalView(Activity a, Ssh ssh) {
        super(a);
        WebView web = new WebView(a);
        WebSettings opts = web.getSettings();
        opts.setAllowFileAccess(false); opts.setAllowContentAccess(false);
        opts.setAllowFileAccessFromFileURLs(false); opts.setAllowUniversalAccessFromFileURLs(false);
        opts.setJavaScriptCanOpenWindowsAutomatically(false); opts.setSupportMultipleWindows(false);
        opts.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        // The virtual HTTPS origin is intercepted locally; unknown URLs always get a local 403.
        opts.setDomStorageEnabled(false); opts.setJavaScriptEnabled(true);
        final AssetManager assets = a.getAssets();
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
            @Override public boolean shouldOverrideUrlLoading(WebView v, String u) { return true; }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                String url = req.getUrl().toString();
                if ("GET".equals(req.getMethod()) && url.startsWith(BASE)) {
                    String n = url.substring(BASE.length()); String mime = null;
                    switch(n) {
                        case "index.html": mime="text/html"; break;
                        case "xterm.js": case "addon-fit.js": case "terminal.js": mime="application/javascript"; break;
                        case "xterm.css": case "terminal.css": mime="text/css"; break;
                    }
                    if (mime != null) try { return new WebResourceResponse(mime,"UTF-8",assets.open("terminal/"+n)); }
                    catch(IOException ignored) { }
                }
                return new WebResourceResponse("text/plain","UTF-8",403,"Blocked",null,new ByteArrayInputStream(new byte[0]));
            }
        });
        web.setDownloadListener((url,agent,disposition,mime,length)->{});
        web.addJavascriptInterface(new Bridge(ssh), "Cyberdeck");
        addView(web,new LayoutParams(-1,-1)); web.loadUrl(BASE+"index.html");
    }

    /** Local asset JS only. No eval, HTML interpolation, external links, file or clipboard bridge. */
    public static final class Bridge {
        private final Ssh ssh;
        private final AtomicBoolean started = new AtomicBoolean();
        private final AtomicInteger dimensions = new AtomicInteger();
        private final ArrayBlockingQueue<byte[]> incoming = new ArrayBlockingQueue<>(32);
        private final ArrayBlockingQueue<byte[]> outgoing = new ArrayBlockingQueue<>(64);
        private volatile boolean done;
        Bridge(Ssh ssh) { this.ssh = ssh; }
        @JavascriptInterface public String skin() { return Skin.now.css(); }
        @JavascriptInterface public void ready(int c, int r) {
            if (!started.compareAndSet(false,true)) return;
            resize(c,r); new Thread(this::runShell,"SSH-shell-read").start();
        }
        @JavascriptInterface public void resize(int c, int r) {
            c = Math.max(2,Math.min(1024,c)); r = Math.max(1,Math.min(512,r)); dimensions.set(c << 16 | r);
        }
        @JavascriptInterface public boolean send(String s) {
            return !done && ssh.isOpen() && s != null && s.length() <= 16384 && outgoing.offer(s.getBytes(StandardCharsets.UTF_8));
        }
        @JavascriptInterface public String read() {
            byte[] bytes = incoming.poll();
            if (bytes == null && done) { bytes = incoming.poll(); if (bytes == null) return "!"; }
            return bytes == null ? "" : Base64.getEncoder().encodeToString(bytes);
        }
        private void runShell() {
            ChannelShell ch = null; Thread writer = null;
            try {
                int size = dimensions.get(); ch = ssh.shell(size >>> 16, size & 65535);
                InputStream in = ch.getInputStream(); OutputStream out = ch.getOutputStream();
                ch.connect(Ssh.TIMEOUT); final ChannelShell channel = ch;
                writer = new Thread(()->writeShell(channel,out,size),"SSH-shell-write"); writer.start();
                byte[] buf = new byte[8192]; int n;
                while ((n=in.read(buf)) != -1) {
                    byte[] copy = Arrays.copyOf(buf,n);
                    while (!incoming.offer(copy,200,TimeUnit.MILLISECONDS)) if (!ssh.isOpen()) return;
                }
            } catch (Exception ignored) { /* No remote error text is passed to HTML. */ }
            finally { done = true; if (writer != null) writer.interrupt(); if (ch != null) ch.disconnect(); outgoing.clear(); }
        }
        private void writeShell(ChannelShell ch, OutputStream out, int size) {
            try {
                while (!done && ssh.isOpen() && ch.isConnected()) {
                    int next = dimensions.get();
                    if(next != size) { ch.setPtySize(next >>> 16,next & 65535,0,0); size=next; }
                    byte[] msg = outgoing.poll(150,TimeUnit.MILLISECONDS);
                    if (msg != null) { out.write(msg); out.flush(); }
                }
            } catch(Exception ignored) { } finally { ch.disconnect(); }
        }
    }
}
