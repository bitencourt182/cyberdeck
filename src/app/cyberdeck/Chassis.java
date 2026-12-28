package app.cyberdeck;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Case behind the controls: a line-art frame for the pages, or the palm rest beside the touchpad. */
final class Chassis extends Drawable {
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path path=new Path();
 private final float d;private final boolean palm;
 Chassis(float density,boolean palm){d=density;this.palm=palm;}
 @Override public void draw(Canvas c){
  Rect b=getBounds();float w=b.width(),h=b.height();c.save();c.translate(b.left,b.top);
  paint.setStyle(Paint.Style.FILL);paint.setColor(palm?Skin.now.casing:MainActivity.BG);c.drawRect(0,0,w,h,paint);
  if(palm){
   float x=w*.055f;
   if(h>=48*d){screw(c,x,16*d);screw(c,w-x,16*d);screw(c,x,h-16*d);screw(c,w-x,h-16*d);}
   // ruler marks, centred between the screws
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.BUTT);paint.setStrokeWidth(1.5f*d);paint.setColor(Skin.now.engraving());
   int n=Math.max(0,(int)((h-76*d)/(5*d))/10*10);
   for(int i=0;i<=n&&n>0;i++){float y=h/2+(i-n/2f)*5*d,len=(i%5==0?14:7)*d;c.drawLine(x-7*d,y,x-7*d+len,y,paint);c.drawLine(w-x+7*d,y,w-x+7*d-len,y,paint);}
  }else{
   // line-art frame: cut corner above, stepped edge with three ports below
   float l=6*d,t=6*d,r=w-6*d,b2=h-6*d,cut=22*d,step=14*d,x=w*.56f;
   path.rewind();path.moveTo(l,t);path.lineTo(r-cut,t);path.lineTo(r,t+cut);path.lineTo(r,b2-step);path.lineTo(x+step,b2-step);path.lineTo(x,b2);path.lineTo(l+cut/2,b2);path.lineTo(l,b2-cut/2);path.close();
   paint.setColor(Skin.now.page);c.drawPath(path,paint);
   int line=Skin.tone(Skin.now.accent,-.45f);
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(d);paint.setColor(line);c.drawPath(path,paint);
   for(int i=0;i<3;i++)c.drawCircle(r-9*d-i*12*d,b2-step/2+d,3.2f*d,paint);
   // ruler along the top, long marks every fifth
   for(int i=0;18*d+i*6*d<r-cut-10*d;i++){float m=18*d+i*6*d;c.drawLine(m,t+3*d,m,t+(i%5==0?10:6)*d,paint);}
   paint.setStyle(Paint.Style.FILL);paint.setColor(Skin.now.mark);
   path.rewind();path.moveTo(r-cut+5*d,t);path.lineTo(r,t);path.lineTo(r,t+cut-5*d);path.close();c.drawPath(path,paint);
  }
  c.restore();
 }
 private void screw(Canvas c,float x,float y){
  int metal=Skin.now.casing;boolean pale=Skin.now.pale();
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
