package app.cyberdeck;

final class DesktopViewport {
 private DesktopViewport(){}
 /** Width of the remote screen: all of it upright; beside the keyboard, half, or less when ten columns of keys need more. */
 static int width(int window,boolean wide,float density){
  if(!wide||window<=0)return Math.max(0,window);
  return window-Math.max(window/2,Math.min(Math.round(400*density),window*3/5));
 }
 static Bounds fit(int w,int h,int imageWidth,int imageHeight){
  float ratio=Math.min((float)w/imageWidth,(float)h/imageHeight);
  float width=imageWidth*ratio,height=imageHeight*ratio;
  return new Bounds((w-width)/2,(h-height)/2,width,height);
 }
 static final class Bounds {
  final float left,top,width,height;
  Bounds(float left,float top,float width,float height){this.left=left;this.top=top;this.width=width;this.height=height;}
 }
}
