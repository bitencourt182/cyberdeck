package app.cyberdeck;

import android.media.*;
import android.os.Build;
import android.view.Surface;
import java.nio.ByteBuffer;
import java.util.Arrays;

/** Hardware H.264 into a Surface, always showing the newest decoded frame. */
final class H264Decoder implements StreamSession.Video {
 interface Listener {
  /** First frame on screen, and again whenever the decoded size changes. */
  void showing(int width,int height);
  void failed(StreamException reason);
 }
 private static final String MIME="video/avc";
 private static final int INPUT_WAIT_US=20000,INPUT_TRIES=5;
 private static final long SILENCE_NS=5_000_000_000L;
 private final Surface surface;private final Listener listener;
 private MediaCodec codec;private Thread output;private byte[] parameters=new byte[0];
 private int width,height,fps;private boolean released;
 private volatile int queued;private volatile long firstQueued;
 H264Decoder(Surface surface,Listener listener){this.surface=surface;this.listener=listener;}

 public synchronized int setup(int width,int height,int fps){this.width=width;this.height=height;this.fps=fps;return choose()==null?StreamSession.NO_DECODER:0;}

 public synchronized int frame(byte[] data,int length,int sps,int pps,boolean idr,long us){
  if(released)return StreamNative.OK;
  try{
   if(idr&&sps>0&&pps>0&&(codec==null||!same(data,sps+pps)))configure(data,sps,pps);
   if(codec==null)return StreamNative.NEED_IDR;
   int i=-1;for(int t=0;t<INPUT_TRIES&&i<0;t++)i=codec.dequeueInputBuffer(INPUT_WAIT_US);
   if(i<0)return StreamNative.NEED_IDR; // decoder is behind: drop and restart from a key frame
   ByteBuffer b=codec.getInputBuffer(i);
   if(b==null||b.capacity()<length)throw new IllegalStateException("quadro de "+length+" bytes");
   b.clear();b.put(data,0,length);codec.queueInputBuffer(i,0,length,us,idr?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);
   if(queued++==0)firstQueued=System.nanoTime();
   return StreamNative.OK;
  }catch(Exception e){drop();released=true;fail("O decodificador H.264 do celular falhou.",e);return StreamNative.OK;}
 }
 private boolean same(byte[] data,int n){if(parameters.length!=n)return false;for(int i=0;i<n;i++)if(parameters[i]!=data[i])return false;return true;}

 private static MediaCodecInfo choose(){
  MediaCodecInfo first=null;
  for(MediaCodecInfo c:new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()){
   if(c.isEncoder()||!Arrays.asList(c.getSupportedTypes()).contains(MIME))continue;
   if(first==null)first=c; // the platform lists its preferred decoder first
   if(Build.VERSION.SDK_INT>=30&&c.isHardwareAccelerated()&&c.getCapabilitiesForType(MIME).isFeatureSupported(MediaCodecInfo.CodecCapabilities.FEATURE_LowLatency))return c;
  }
  return first;
 }
 private void configure(byte[] data,int sps,int pps)throws Exception{
  drop();
  MediaCodecInfo info=choose();if(info==null)throw new IllegalStateException("sem decodificador");
  Exception last=null;
  for(int effort=2;effort>=0;effort--){ // vendor hints, then the documented key alone, then a plain decoder
   MediaCodec c=null;
   try{
    MediaFormat f=MediaFormat.createVideoFormat(MIME,width,height);
    f.setByteBuffer("csd-0",ByteBuffer.wrap(Arrays.copyOf(data,sps)));f.setByteBuffer("csd-1",ByteBuffer.wrap(Arrays.copyOfRange(data,sps,sps+pps)));
    f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE,2<<20);f.setInteger(MediaFormat.KEY_FRAME_RATE,fps);
    f.setInteger(MediaFormat.KEY_COLOR_STANDARD,MediaFormat.COLOR_STANDARD_BT709);f.setInteger(MediaFormat.KEY_COLOR_RANGE,MediaFormat.COLOR_RANGE_LIMITED);f.setInteger(MediaFormat.KEY_COLOR_TRANSFER,MediaFormat.COLOR_TRANSFER_SDR_VIDEO);
    if(effort>0){f.setInteger("low-latency",1);f.setInteger(MediaFormat.KEY_PRIORITY,0);}
    if(effort>1){
     String n=info.getName().toLowerCase(java.util.Locale.ROOT);
     if(n.contains("qti")||n.contains("qcom")){f.setInteger("vendor.qti-ext-dec-low-latency.enable",1);f.setInteger("vendor.qti-ext-dec-picture-order.enable",1);f.setInteger(MediaFormat.KEY_OPERATING_RATE,Short.MAX_VALUE);}
     if(n.contains("exynos"))f.setInteger("vendor.rtc-ext-dec-low-latency.enable",1);
    }
    c=MediaCodec.createByCodecName(info.getName());c.configure(f,surface,null,0);c.setVideoScalingMode(MediaCodec.VIDEO_SCALING_MODE_SCALE_TO_FIT);c.start();
    codec=c;parameters=Arrays.copyOf(data,sps+pps);queued=0;
    final MediaCodec running=c;output=new Thread(()->show(running),"cyberdeck-video");output.setPriority(Thread.MAX_PRIORITY);output.start();
    return;
   }catch(Exception e){last=e;codec=null;if(c!=null)c.release();}
  }
  throw last;
 }
 private void show(MediaCodec c){
  MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();boolean any=false;int w=width,h=height;
  try{
   while(!Thread.currentThread().isInterrupted()){
    int newest=-1;
    for(int i=c.dequeueOutputBuffer(info,10000);i!=MediaCodec.INFO_TRY_AGAIN_LATER;i=c.dequeueOutputBuffer(info,0)){
     if(i>=0){if(newest>=0)c.releaseOutputBuffer(newest,false);newest=i;}
     else if(i==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
      MediaFormat f=c.getOutputFormat();
      int nw=f.containsKey("crop-right")?f.getInteger("crop-right")-f.getInteger("crop-left")+1:f.getInteger(MediaFormat.KEY_WIDTH);
      int nh=f.containsKey("crop-bottom")?f.getInteger("crop-bottom")-f.getInteger("crop-top")+1:f.getInteger(MediaFormat.KEY_HEIGHT);
      if(any&&(nw!=w||nh!=h))listener.showing(nw,nh);w=nw;h=nh;
     }
    }
    if(newest>=0){c.releaseOutputBuffer(newest,true);if(!any){any=true;listener.showing(w,h);}}
    else if(!any&&queued>=15&&System.nanoTime()-firstQueued>SILENCE_NS){fail("O vídeo chegou, mas o decodificador não produziu imagem.",null);return;}
   }
  }catch(IllegalStateException e){if(!Thread.currentThread().isInterrupted())fail("O decodificador H.264 do celular falhou.",e);}
 }
 private void fail(String m,Throwable cause){listener.failed(new StreamException(StreamException.Kind.DECODER,m,cause));}
 private void drop(){
  if(output!=null){output.interrupt();try{output.join(1000);}catch(InterruptedException e){Thread.currentThread().interrupt();}output=null;}
  if(codec!=null){try{codec.stop();}catch(IllegalStateException ignored){}codec.release();codec=null;}
 }
 /** Must finish before the Surface goes away. */
 synchronized void release(){released=true;drop();}
}
