package app.cyberdeck;

final class DesktopViewport {
 private DesktopViewport(){}
 static int height(int width,int available,int desiredControls){
  if(width<=0||available<=0)return 0;
  int reserve=Math.min(desiredControls,available-available/3);
  return Math.min(width,available-reserve);
 }
 /** Side of the square between two keyboard halves, each at least {@code half} wide when there is room. */
 static int split(int width,int height,int half){
  if(width<=0||height<=0)return 0;
  return Math.min(height,Math.max(width-2*half,width/3));
 }
 static Bounds fit(int w,int h,int imageWidth,int imageHeight){
  float ratio=(float)Math.min(w,h)/Math.max(imageWidth,imageHeight);
  float width=imageWidth*ratio,height=imageHeight*ratio;
  return new Bounds((w-width)/2,(h-height)/2,width,height);
 }
 static final class Bounds {
  final float left,top,width,height;
  Bounds(float left,float top,float width,float height){this.left=left;this.top=top;this.width=width;this.height=height;}
 }
}
