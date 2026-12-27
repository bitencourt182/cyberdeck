package app.cyberdeck;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/** Plays the VM's sound. Losing it must never end the session, so every failure just means silence. */
final class Speaker implements StreamSession.Audio {
 /** Absorbs network jitter; the bridge separately drops audio that falls further behind. */
 private static final int BUFFER_MS=80;
 private AudioTrack track;private int rate,channels;private boolean released;
 // What happened, for report(): nothing else on the phone tells where the sound stopped.
 private boolean opened;private String problem;private long received,played;private volatile int peak;
 public synchronized void open(int rate,int channels){
  if(released)return;
  drop();opened=true;this.rate=rate;this.channels=channels;
  try{
   int mask=channels==1?AudioFormat.CHANNEL_OUT_MONO:AudioFormat.CHANNEL_OUT_STEREO;
   int bytes=Math.max(AudioTrack.getMinBufferSize(rate,mask,AudioFormat.ENCODING_PCM_16BIT),rate*channels*2*BUFFER_MS/1000);
   track=new AudioTrack.Builder()
    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build())
    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(mask).build())
    .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(bytes).build();
   track.play();
  }catch(RuntimeException e){problem=String.valueOf(e.getMessage());drop();}
 }
 public void play(short[] pcm,int frames){
  AudioTrack t;int c;synchronized(this){t=track;c=channels;received+=frames;}
  int top=peak;for(int i=0;i<frames*c;i++)top=Math.max(top,Math.abs((int)pcm[i]));peak=top;
  // Outside the lock: write() blocks while the buffer is full and release() must still get in.
  if(t!=null)try{int r=t.write(pcm,0,frames*c);if(r<0)synchronized(this){if(!released)problem="erro "+r;}}catch(IllegalStateException closing){}
 }
 private void drop(){
  if(track==null)return;
  try{played+=track.getPlaybackHeadPosition()&0xffffffffL;track.pause();track.flush();}catch(IllegalStateException ignored){}
  track.release();track=null;
 }
 synchronized void release(){released=true;drop();}
 /** Call after release(). Volume in percent. */
 synchronized String report(int volume){return SoundReport.describe(opened,problem,rate,received,peak,played,volume);}
}
