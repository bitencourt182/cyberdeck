package app.cyberdeck;

/** JNI over the unmodified moonlight-common-c. The core is a process-wide singleton; StreamSession owns its lifetime. */
final class StreamNative implements StreamInput.Port {
 interface Listener {
  int video(int format,int width,int height,int fps);
  /** {@code data} is reused between calls: SPS, PPS (their lengths are zero except on IDR frames), then the picture, in Annex B. */
  int frame(byte[] data,int length,int sps,int pps,boolean idr,long presentationUs);
  void audio(int rate,int channels);
  /** Interleaved 16-bit PCM; {@code pcm} is reused between calls. Blocking here paces playback. */
  void samples(short[] pcm,int frames);
  void started();
  void stageFailed(int stage,int error);
  void terminated(int error);
 }
 static final int OK=0,NEED_IDR=-1;
 static {System.loadLibrary("moonlight-common-c");System.loadLibrary("cyberdeck_stream");}
 static native String launchQuery();
 static native int start(Listener listener,String host,String appVersion,String gfeVersion,String sessionUrl,int codecs,int width,int height,int fps,int kbps,byte[] key,byte[] iv);
 static native void interrupt();
 static native void stop();
 static native int sendKey(int vk,boolean down,int modifiers);
 static native int sendButton(int button,boolean down);
 static native int sendMove(int dx,int dy);
 static native int sendScroll(int clicks);
 static native int sendText(byte[] utf8);
 public int key(int vk,boolean down,int modifiers){return sendKey(vk,down,modifiers);}
 public int button(int button,boolean down){return sendButton(button,down);}
 public int move(int dx,int dy){return sendMove(dx,dy);}
 public int scroll(int clicks){return sendScroll(clicks);}
 public int text(String s){return sendText(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
}
