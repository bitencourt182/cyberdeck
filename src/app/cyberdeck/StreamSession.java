package app.cyberdeck;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/** One stream: starts the core, routes video to a sink and input to the host, and reports a single ending. */
final class StreamSession implements StreamNative.Listener {
 static final int NO_DECODER=-9001;
 interface Video {
  /** Returns 0, or NO_DECODER. */
  int setup(int width,int height,int fps);
  int frame(byte[] data,int length,int sps,int pps,boolean idr,long presentationUs);
 }
 interface Audio {
  void open(int rate,int channels);
  void play(short[] pcm,int frames);
 }
 interface Events {
  void started();
  /** At most once, from any thread, and never after close(). */
  void ended(StreamException reason);
 }
 private static final ReentrantLock CORE=new ReentrantLock(true);
 private static volatile StreamSession owner;
 private final Video video;private final Audio audio;private final Events events;
 final StreamInput input;
 private boolean over; // guarded by this
 private volatile boolean closed;

 StreamSession(Video video,Audio audio,Events events){this.video=video;this.audio=audio;this.events=events;input=new StreamInput(new StreamNative());}

 /** Blocks until connected or failed; both outcomes arrive through Events. */
 void start(StreamHost.Launch l){
  CORE.lock();
  try{
   if(closed)return;
   owner=this;
   int r=StreamNative.start(this,l.host,l.appVersion,l.gfeVersion,l.sessionUrl,l.codecs,l.width,l.height,l.fps,Resolution.kbps(l.width,l.height),l.key,l.iv);
   if(r!=0){owner=null;end(stage(0,r));}
  }finally{CORE.unlock();}
 }
 /** Releases every key and button, then stops the core, which drains queued input first. Blocks: call off the main thread. */
 void close(){
  input.close();
  synchronized(this){closed=true;over=true;}
  try{
   while(!CORE.tryLock(100,TimeUnit.MILLISECONDS))if(owner==this)StreamNative.interrupt();
  }catch(InterruptedException e){Thread.currentThread().interrupt();CORE.lock();}
  try{if(owner==this){StreamNative.stop();owner=null;}}finally{CORE.unlock();}
 }
 void fail(StreamException reason){end(reason);}
 private void end(StreamException reason){synchronized(this){if(over)return;over=true;}events.ended(reason);}

 public int video(int format,int width,int height,int fps){return (format&0xf)==0?NO_DECODER:video.setup(width,height,fps);}
 public int frame(byte[] data,int length,int sps,int pps,boolean idr,long us){return closed?StreamNative.OK:video.frame(data,length,sps,pps,idr,us);}
 public void audio(int rate,int channels){if(!closed)audio.open(rate,channels);}
 public void samples(short[] pcm,int frames){if(!closed)audio.play(pcm,frames);}
 public void started(){synchronized(this){if(over)return;}events.started();}
 public void stageFailed(int stage,int error){end(stage(stage,error));}
 public void terminated(int error){end(ending(error));}

 static StreamException stage(int stage,int error){
  if(error==NO_DECODER)return new StreamException(StreamException.Kind.DECODER,"Este celular não abriu o decodificador H.264.");
  if(stage==4&&error>0&&error>=400)return new StreamException(StreamException.Kind.HOST,"O Sunshine recusou a negociação (código "+error+").");
  String port=stage==4?"porta TCP 48010":stage==8?"porta UDP 47999":stage==9?"porta UDP 47998":stage==10?"porta UDP 48000":"portas 47984 a 48010";
  return new StreamException(StreamException.Kind.ROUTE,"A sessão não foi estabelecida ("+port+", erro "+error+").");
 }
 static StreamException ending(int error){
  switch(error){
   case 0:return new StreamException(StreamException.Kind.HOST,"O servidor encerrou a sessão.");
   case -100:return new StreamException(StreamException.Kind.CAPTURE,"Nenhum vídeo chegou. A captura parou na VM ou a porta UDP 47998 está bloqueada.");
   case -102:case -103:case -104:return new StreamException(StreamException.Kind.CAPTURE,"A captura de tela falhou na VM (erro "+error+").");
   case -101:return new StreamException(StreamException.Kind.ROUTE,"O vídeo chegou incompleto: a rede está perdendo pacotes demais.");
   default:return new StreamException(StreamException.Kind.ROUTE,"A conexão de streaming caiu (erro "+error+").");
  }
 }
}
