package app.pocket;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import org.xmlpull.v1.XmlPullParser;

/** Machined plate with two cut corners: the one shape shared by buttons, keys and the touchpad. */
public final class Plate extends Drawable {
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path path=new Path();
 private int top,bottom,edge;private final boolean button;private float density,cut,inset;private boolean enabled=true;private int alpha=255;
 /** Button face; inflated from res/drawable/pocket_button.xml. */
 public Plate(){density=1;cut=10;inset=3;button=true;}
 Plate(float density,int top,int bottom,int edge,int cut){this.density=density;this.top=top;this.bottom=bottom;this.edge=edge;this.cut=cut;button=false;}
 @Override public void inflate(Resources r,XmlPullParser p,AttributeSet a,Resources.Theme t){density=r.getDisplayMetrics().density;}
 @Override public boolean isStateful(){return true;}
 @Override protected boolean onStateChange(int[] state){
  boolean on=false;for(int s:state)on|=s==android.R.attr.state_enabled;
  if(on==enabled)return false;enabled=on;invalidateSelf();return true;
 }
 static void outline(Path p,float l,float t,float r,float b,float cut){
  float c=Math.min(cut,Math.min(r-l,b-t)/3);p.rewind();
  p.moveTo(l+c,t);p.lineTo(r,t);p.lineTo(r,b-c);p.lineTo(r-c,b);p.lineTo(l,b);p.lineTo(l,t+c);p.close();
 }
 @Override public void draw(Canvas c){
  if(button){edge=Skin.now.accent;top=Skin.tone(edge,-.78f);bottom=Skin.tone(edge,-.86f);} // the theme may change after inflation
  Rect b=getBounds();float half=density/2,in=inset*density+half;if(b.width()<4*density||b.height()<4*density)return;
  outline(path,b.left+half,b.top+in,b.right-half,b.bottom-in,cut*density);
  int a=enabled?alpha:alpha*2/5;
  paint.setStyle(Paint.Style.FILL);paint.setShader(new LinearGradient(0,b.top,0,b.bottom,top,bottom,Shader.TileMode.CLAMP));paint.setAlpha(a);c.drawPath(path,paint);
  paint.setShader(null);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(density);paint.setColor(edge);paint.setAlpha(a);c.drawPath(path,paint);
 }
 @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
 @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
