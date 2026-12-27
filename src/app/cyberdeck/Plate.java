package app.cyberdeck;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import org.xmlpull.v1.XmlPullParser;

/** Plates: keys and the touchpad with two cut corners, and the flat line-art faces of the app's buttons and fields. */
public final class Plate extends Drawable {
 /** LINE: plain outline. NAV: leads somewhere. SOLID: the main action. DANGER: deletes. FIELD: text input. */
 static final int LINE=0,NAV=1,SOLID=2,DANGER=3,FIELD=4;
 int kind=LINE;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path path=new Path();
 private int top,bottom,edge;private final boolean button;private float density,cut,inset;private boolean enabled=true,focused;private int alpha=255;
 /** Button face; inflated from res/drawable/deck_button.xml. */
 public Plate(){density=1;cut=10;inset=3;button=true;}
 Plate(float density,int top,int bottom,int edge,int cut){this.density=density;this.top=top;this.bottom=bottom;this.edge=edge;this.cut=cut;button=false;}
 @Override public void inflate(Resources r,XmlPullParser p,AttributeSet a,Resources.Theme t){density=r.getDisplayMetrics().density;}
 void density(Resources r){density=r.getDisplayMetrics().density;}
 @Override public boolean isStateful(){return true;}
 @Override protected boolean onStateChange(int[] state){
  boolean on=false,focus=false;for(int s:state){on|=s==android.R.attr.state_enabled;focus|=s==android.R.attr.state_focused;}
  if(on==enabled&&focus==focused)return false;enabled=on;focused=focus;invalidateSelf();return true;
 }
 static void outline(Path p,float l,float t,float r,float b,float cut){
  float c=Math.min(cut,Math.min(r-l,b-t)/3);p.rewind();
  p.moveTo(l+c,t);p.lineTo(r,t);p.lineTo(r,b-c);p.lineTo(r-c,b);p.lineTo(l,b);p.lineTo(l,t+c);p.close();
 }
 @Override public void draw(Canvas c){
  if(button){face(c);return;}
  Rect b=getBounds();float half=density/2,in=inset*density+half;if(b.width()<4*density||b.height()<4*density)return;
  outline(path,b.left+half,b.top+in,b.right-half,b.bottom-in,cut*density);
  int a=enabled?alpha:alpha*2/5;
  paint.setStyle(Paint.Style.FILL);paint.setShader(new LinearGradient(0,b.top,0,b.bottom,top,bottom,Shader.TileMode.CLAMP));paint.setAlpha(a);c.drawPath(path,paint);
  paint.setShader(null);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(density);paint.setColor(edge);paint.setAlpha(a);c.drawPath(path,paint);
 }
 /** Colors are read here, not when inflated: the theme may have changed since. */
 private void face(Canvas c){
  Rect b=getBounds();float d=density,l=b.left+d/2,t=b.top+3*d,r=b.right-d/2,e=b.bottom-3*d,cut=11*d;if(r-l<8*d||e-t<8*d)return;
  Skin s=Skin.now;boolean solid=kind==SOLID&&enabled;int a=enabled?alpha:alpha/2,line=kind==DANGER?MainActivity.ERROR:kind==FIELD&&!focused?Skin.tone(s.accent,-.35f):s.accent;
  path.rewind();path.moveTo(l,t);path.lineTo(r,t);path.lineTo(r,e-cut);path.lineTo(r-cut,e);path.lineTo(l,e);path.close();
  paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setColor(solid?s.light:Skin.tone(line,-.86f));paint.setAlpha(a);c.drawPath(path,paint);
  if(solid){
   paint.setColor(Skin.inkOn(s.light));paint.setAlpha(a);if(r-l>200*d)Motif.hatch(c,paint,r-52*d,(t+e)/2-8*d,r-14*d,(t+e)/2+8*d,3.5f*d);return;
  }
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(d);paint.setColor(line);paint.setAlpha(a);c.drawPath(path,paint);
  // filled corner, as on a label plate
  float k=(kind==FIELD?6:8)*d;paint.setStyle(Paint.Style.FILL);path.rewind();path.moveTo(l,t);path.lineTo(l+k,t);path.lineTo(l,t+k);path.close();c.drawPath(path,paint);
  if(kind==NAV)for(int i=0;i<3;i++)Motif.chevron(c,paint,r-46*d+i*10*d,(t+e)/2-6*d,12*d,i==2,d);
 }
 private Plate(Plate p){density=p.density;top=p.top;bottom=p.bottom;edge=p.edge;cut=p.cut;inset=p.inset;button=p.button;} // kind belongs to one button: the resource cache copies from a live instance
 /** Without this Android hands the same instance, bounds included, to every button inflated from the resource. */
 @Override public ConstantState getConstantState(){
  return new ConstantState(){
   @Override public Drawable newDrawable(){return new Plate(Plate.this);}
   @Override public int getChangingConfigurations(){return 0;}
  };
 }
 @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
 @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);invalidateSelf();}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
