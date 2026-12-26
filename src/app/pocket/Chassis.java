package app.pocket;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Case behind the controls: a framed panel for the pages, or the palm rest with vents beside the touchpad. */
final class Chassis extends Drawable {
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path path=new Path();
 private final float d;private final boolean palm;
 Chassis(float density,boolean palm){d=density;this.palm=palm;}
 @Override public void draw(Canvas c){
  Rect b=getBounds();float w=b.width(),h=b.height();c.save();c.translate(b.left,b.top);
  paint.setStyle(Paint.Style.FILL);paint.setColor(palm?Skin.now.casing:MainActivity.BG);c.drawRect(0,0,w,h,paint);
  if(palm){
   float x=w*.055f;
   screw(c,x,16*d);screw(c,w-x,16*d);screw(c,x,h-16*d);screw(c,w-x,h-16*d);
   // vents, centred between the screws
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(3*d);paint.setColor(Skin.tone(Skin.now.casing,-.7f));
   int n=Math.min(9,(int)((h-80*d)/(9*d)));
   for(int i=0;i<n;i++){float y=h/2+(i-(n-1)/2f)*9*d;c.drawLine(x-7*d,y,x+7*d,y,paint);c.drawLine(w-x-7*d,y,w-x+7*d,y,paint);}
  }else{
   Plate.outline(path,6*d,6*d,w-6*d,h-6*d,22*d);
   paint.setColor(Skin.now.page);c.drawPath(path,paint);
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(d);paint.setColor(Skin.tone(Skin.now.page,.16f));c.drawPath(path,paint);
   screw(c,w-19*d,19*d);screw(c,19*d,h-19*d);
   // amber tick along each cut corner
   paint.setStrokeWidth(2*d);paint.setColor(Skin.now.mark);
   c.drawLine(11*d,23*d,23*d,11*d,paint);c.drawLine(w-23*d,h-11*d,w-11*d,h-23*d,paint);
  }
  c.restore();
 }
 private void screw(Canvas c,float x,float y){
  int metal=palm?Skin.now.casing:Skin.now.page;boolean pale=palm&&Skin.now.pale();
  paint.setStrokeCap(Paint.Cap.BUTT);
  paint.setStyle(Paint.Style.FILL);paint.setColor(Skin.tone(metal,pale?-.12f:.12f));c.drawCircle(x,y,5*d,paint);
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(d);paint.setColor(Skin.tone(metal,pale?-.35f:.24f));c.drawCircle(x,y,5*d,paint);
  paint.setStrokeWidth(1.4f*d);paint.setColor(Skin.tone(metal,-.75f));
  float r=2.6f*d;c.drawLine(x-r,y-r,x+r,y+r,paint);c.drawLine(x-r,y+r,x+r,y-r,paint);
 }
 @Override public void setAlpha(int a){}
 @Override public void setColorFilter(ColorFilter f){}
 @Override public int getOpacity(){return PixelFormat.OPAQUE;}
}
