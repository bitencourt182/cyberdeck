package app.pocket;

import android.app.Activity;
import android.view.*;
import android.widget.*;

/** Square remote screen above the notebook deck. Create and close on the main thread. */
final class StreamView extends LinearLayout implements SurfaceHolder.Callback {
 static final int FPS=30;
 interface Listener {void ended(StreamException reason);}
 private final StreamHost.Launch launch;private final Listener listener;
 private final FrameLayout viewport;private final SurfaceView screen;private final TextView status;private final NotebookDeck deck;
 private H264Decoder decoder;private StreamSession session;private final Speaker speaker=new Speaker();
 private int imageWidth,imageHeight;private boolean showing,closed;

 StreamView(Activity a,StreamHost.Launch launch,Listener listener){
  super(a);this.launch=launch;imageWidth=launch.width;imageHeight=launch.height;this.listener=listener;setOrientation(VERTICAL);setBackgroundColor(MainActivity.BG);setKeepScreenOn(true);
  viewport=new FrameLayout(a);addView(viewport,new LayoutParams(-1,0));
  screen=new SurfaceView(a);screen.setContentDescription("Tela da VM");screen.getHolder().addCallback(this);
  viewport.addView(screen,new FrameLayout.LayoutParams(0,0,Gravity.CENTER));
  status=new TextView(a);status.setTextColor(MainActivity.FG);status.setGravity(Gravity.CENTER);status.setBackgroundColor(MainActivity.BG);status.setText("Aguardando o vídeo da VM…");
  viewport.addView(status,new FrameLayout.LayoutParams(-1,-1));
  deck=new NotebookDeck(a,new NotebookDeck.Input(){
   public void move(float dx,float dy){if(showing){double scale=(double)imageWidth/Math.max(1,screen.getWidth());session.input.move(dx*scale,dy*scale);}}
   public void click(int button){if(showing)session.input.click(button);}
   public void scroll(int clicks){if(showing)session.input.scroll(clicks);}
   public void keys(int[] symbols,boolean ctrl,boolean shift,boolean superKey){if(showing)session.input.keys(symbols,ctrl,shift,superKey);}
  });
  deck.setVisibility(INVISIBLE);addView(deck,new LayoutParams(-1,0,1)); // keeps its place, so the surface is never resized
 }
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  int w=MeasureSpec.getSize(widthSpec),h=MeasureSpec.getSize(heightSpec);
  int side=DesktopViewport.height(w,h,Math.round(getResources().getDisplayMetrics().density*330));
  viewport.getLayoutParams().height=side;
  DesktopViewport.Bounds b=DesktopViewport.fit(w,side,imageWidth,imageHeight);
  screen.getLayoutParams().width=Math.round(b.width);screen.getLayoutParams().height=Math.round(b.height);
  super.onMeasure(widthSpec,heightSpec);
 }
 public void surfaceCreated(SurfaceHolder holder){
  if(closed||session!=null)return;
  decoder=new H264Decoder(holder.getSurface(),new H264Decoder.Listener(){
   public void showing(int w,int h){post(()->show(w,h));}
   public void failed(StreamException e){session.fail(e);}
  });
  session=new StreamSession(decoder,speaker,new StreamSession.Events(){
   public void started(){}
   public void ended(StreamException e){post(()->end(e));}
  });
  final StreamSession s=session;new Thread(()->s.start(launch),"pocket-stream").start();
 }
 public void surfaceChanged(SurfaceHolder h,int format,int w,int height){}
 public void surfaceDestroyed(SurfaceHolder h){
  if(decoder!=null)decoder.release(); // the codec may not outlive its surface
  // Normally onStop() follows and closes this view; report only if it does not.
  postDelayed(()->end(new StreamException(StreamException.Kind.DECODER,"A tela de vídeo foi fechada pelo Android.")),1000);
 }
 private void show(int w,int h){
  if(closed)return;
  imageWidth=w;imageHeight=h;requestLayout();showing=true;status.setVisibility(GONE);deck.setVisibility(VISIBLE);
 }
 String sound(int volume){return speaker.report(volume);}
 private void end(StreamException e){if(closed)return;close();listener.ended(e);}
 /** Releases keys and buttons at once; the core and codec stop in the background. */
 void close(){
  if(closed)return;
  closed=true;showing=false;deck.setVisibility(INVISIBLE);
  speaker.release();final StreamSession s=session;final H264Decoder d=decoder;if(s==null)return;
  s.input.close();new Thread(()->{s.close();d.release();},"pocket-stream-close").start();
 }
}
