package app.cyberdeck;

import android.app.Activity;
import android.view.*;
import android.widget.*;

/** Square remote screen: above the notebook deck in portrait, between the keyboard halves in landscape. Create and close on the main thread. */
final class StreamView extends ViewGroup implements SurfaceHolder.Callback {
 static final int FPS=30;
 interface Listener {void ended(StreamException reason);}
 private final StreamHost.Launch launch;private final Listener listener;
 final FrameLayout viewport;final SurfaceView screen;final TextView status;final NotebookDeck deck;private ScreenPad pad;private boolean wide,ready;
 private H264Decoder decoder;private StreamSession session;private final Speaker speaker=new Speaker();
 private int imageWidth,imageHeight;private boolean showing,closed;

 StreamView(Activity a,StreamHost.Launch launch,Listener listener){
  super(a);this.launch=launch;imageWidth=launch.width;imageHeight=launch.height;this.listener=listener;setBackgroundColor(MainActivity.BG);setKeepScreenOn(true);
  viewport=new FrameLayout(a);addView(viewport);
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
  addView(deck);addView(deck.left);addView(deck.right);arrange(getResources().getConfiguration());
 }
 /** Rotating only moves views around: the surface, the codec and the connection stay as they are. */
 @Override protected void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);arrange(c);}
 private void arrange(android.content.res.Configuration c){
  wide=c.orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;deck.setSplit(wide);
  if(wide&&pad==null)pad=new ScreenPad(viewport,deck.input);else if(!wide&&pad!=null){pad.detach();pad=null;}
  viewport.setContentDescription(wide?"Tela da VM. Deslize para mover o ponteiro, toque para clique esquerdo, segure para clique direito, dois dedos para rolar.":null);
  controls(ready);
 }
 /** Hidden controls keep their place, so the surface is not resized when they appear. */
 void controls(boolean on){
  ready=on;int shown=on?VISIBLE:INVISIBLE;
  deck.setVisibility(wide?GONE:shown);deck.left.setVisibility(wide?shown:GONE);deck.right.setVisibility(wide?shown:GONE);requestLayout();
 }
 private static void exactly(View v,int w,int h){v.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));}
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  int w=MeasureSpec.getSize(widthSpec),h=MeasureSpec.getSize(heightSpec);float d=getResources().getDisplayMetrics().density;setMeasuredDimension(w,h);
  int side=wide?DesktopViewport.split(w,h,Math.round(d*180)):DesktopViewport.height(w,h,Math.round(d*330)),half=(w-side)/2;
  int areaW=wide?side:w,areaH=wide?h:side;
  DesktopViewport.Bounds b=DesktopViewport.fit(areaW,areaH,imageWidth,imageHeight);
  screen.getLayoutParams().width=Math.round(b.width);screen.getLayoutParams().height=Math.round(b.height);
  exactly(viewport,areaW,areaH);
  if(wide){exactly(deck.left,half,h);exactly(deck.right,w-side-half,h);}else exactly(deck,w,h-side);
 }
 @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
  int w=r-l,h=b-t,vw=viewport.getMeasuredWidth(),vh=viewport.getMeasuredHeight();
  if(!wide){viewport.layout(0,0,vw,vh);deck.layout(0,vh,w,h);return;}
  int x=deck.left.getMeasuredWidth();deck.left.layout(0,0,x,h);viewport.layout(x,0,x+vw,h);deck.right.layout(x+vw,0,w,h);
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
  final StreamSession s=session;new Thread(()->s.start(launch),"cyberdeck-stream").start();
 }
 public void surfaceChanged(SurfaceHolder h,int format,int w,int height){}
 public void surfaceDestroyed(SurfaceHolder h){
  if(decoder!=null)decoder.release(); // the codec may not outlive its surface
  // Normally onStop() follows and closes this view; report only if it does not.
  postDelayed(()->end(new StreamException(StreamException.Kind.DECODER,"A tela de vídeo foi fechada pelo Android.")),1000);
 }
 private void show(int w,int h){
  if(closed)return;
  imageWidth=w;imageHeight=h;screen.requestLayout();showing=true;status.setVisibility(GONE);controls(true);
 }
 String sound(int volume){return speaker.report(volume);}
 private void end(StreamException e){if(closed)return;close();listener.ended(e);}
 /** Releases keys and buttons at once; the core and codec stop in the background. */
 void close(){
  if(closed)return;
  closed=true;showing=false;controls(false);
  speaker.release();final StreamSession s=session;final H264Decoder d=decoder;if(s==null)return;
  s.input.close();new Thread(()->{s.close();d.release();},"cyberdeck-stream-close").start();
 }
}
