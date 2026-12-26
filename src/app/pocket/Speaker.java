package app.pocket;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/** Plays the VM's sound. Losing it must never end the session, so every failure just means silence. */
final class Speaker implements StreamSession.Audio {
 /** Absorbs network jitter; the bridge separately drops audio that falls further behind. */
 private static final int BUFFER_MS=80;
 private AudioTrack track;private int channels;private boolean released;
 public synchronized void open(int rate,int channels){
  if(released)return;
  drop();this.channels=channels;
  try{
   int mask=channels==1?AudioFormat.CHANNEL_OUT_MONO:AudioFormat.CHANNEL_OUT_STEREO;
   int bytes=Math.max(AudioTrack.getMinBufferSize(rate,mask,AudioFormat.ENCODING_PCM_16BIT),rate*channels*2*BUFFER_MS/1000);
   track=new AudioTrack.Builder()
    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build())
    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(mask).build())
    .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(bytes).build();
   track.play();
  }catch(RuntimeException e){drop();}
 }
 public void play(short[] pcm,int frames){
  AudioTrack t;int c;synchronized(this){t=track;c=channels;}
  // Outside the lock: write() blocks while the buffer is full and release() must still get in.
  if(t!=null)try{t.write(pcm,0,frames*c);}catch(IllegalStateException released){}
 }
 private void drop(){if(track!=null){try{track.pause();track.flush();}catch(IllegalStateException ignored){}track.release();track=null;}}
 synchronized void release(){released=true;drop();}
}
