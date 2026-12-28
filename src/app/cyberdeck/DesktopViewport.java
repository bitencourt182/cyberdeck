package app.cyberdeck;

final class DesktopViewport {
 private DesktopViewport(){}
 /** Height of the remote screen: all of it sideways; upright, what the keyboard leaves, and at least a third. */
 static int height(int window,boolean wide,int keyboard){
  if(wide||window<=0)return Math.max(0,window);
  return Math.max(window/3,window-keyboard);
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
