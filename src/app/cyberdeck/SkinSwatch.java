package app.cyberdeck;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Six keys on a piece of the case: enough to recognise a theme before choosing it. */
final class SkinSwatch extends Drawable {
 private final Skin s;private final float d;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path path=new Path();
 SkinSwatch(float density,Skin skin){d=density;s=skin;setBounds(0,0,getIntrinsicWidth(),getIntrinsicHeight());}
 @Override public int getIntrinsicWidth(){return Math.round(94*d);}
 @Override public int getIntrinsicHeight(){return Math.round(50*d);}
 private void plate(Canvas c,float l,float t,float r,float b,float cut,int fill,int edge){
  Plate.outline(path,l,t,r,b,cut);paint.setStyle(Paint.Style.FILL);paint.setColor(fill);c.drawPath(path,paint);
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(d);paint.setColor(edge);c.drawPath(path,paint);
 }
 @Override public void draw(Canvas c){
  Rect b=getBounds();c.save();c.translate(b.left,b.top);
  plate(c,d,d,b.width()-d,b.height()-d,7*d,s.casing,s.line());
  int[] caps={s.hot,s.key,s.key,s.mod,s.key,s.accent};
  for(int i=0;i<6;i++){
   float x=8*d+(i%3)*27*d,y=8*d+(i/3)*18*d;
   plate(c,x,y,x+24*d,y+15*d,3*d,caps[i],Skin.tone(caps[i],s.pale()?-.25f:.18f));
  }
  c.restore();
 }
 @Override public void setAlpha(int a){}
 @Override public void setColorFilter(ColorFilter f){}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
