package app.cyberdeck;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import android.widget.TextView;

/** Line-art ornaments of the interface: hatching, chevrons, diamonds and a checker strip. */
final class Motif extends View {
 static final int CHEVRONS=0,CHECKER=1,LOADING=2;
 private final int kind,color;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final float d;
 Motif(Context c,int kind,int color){super(c);this.kind=kind;this.color=color;d=getResources().getDisplayMetrics().density;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
 @Override protected void onDraw(Canvas c){
  float w=getWidth(),h=getHeight();paint.setColor(color);
  if(kind==CHECKER){
   float s=h/2;for(int i=0;(i+1)*s<=w;i++)c.drawRect(i*s,i%2*s,(i+1)*s,(i%2+1)*s,paint);return;
  }
  float step=h*.95f;int n=(int)((w-h*.4f)/step),lit=(int)(SystemClock.uptimeMillis()/110%Math.max(1,n));
  for(int i=0;i<n;i++)chevron(c,paint,i*step+d,d,h-2*d,kind==LOADING?(i-lit+n)%n>n-4:i%2==0,d);
  if(kind==LOADING)postInvalidateDelayed(110);
 }
 static void chevron(Canvas c,Paint p,float x,float y,float h,boolean solid,float line){
  Path k=new Path();float a=h*.42f,t=h*.38f;
  k.moveTo(x,y);k.lineTo(x+t,y);k.lineTo(x+t+a,y+h/2);k.lineTo(x+t,y+h);k.lineTo(x,y+h);k.lineTo(x+a,y+h/2);k.close();
  p.setStyle(solid?Paint.Style.FILL:Paint.Style.STROKE);p.setStrokeWidth(line);c.drawPath(k,p);p.setStyle(Paint.Style.FILL);
 }
 /** Diagonal stripes clipped to the box. */
 static void hatch(Canvas c,Paint p,float l,float t,float r,float b,float width){
  c.save();c.clipRect(l,t,r,b);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.BUTT);p.setStrokeWidth(width);
  float h=b-t,o=width;for(float x=l-h;x<r+h;x+=width*2.4f)c.drawLine(x-o,b+o,x+h+o,t-o,p);
  p.setStyle(Paint.Style.FILL);c.restore();
 }

 /** Page title: a solid block around the words, hatching to the end of the line. */
 static final class Header extends TextView {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path path=new Path();private final float d;
  Header(Context c,String s){
   super(c);d=getResources().getDisplayMetrics().density;setText(s);setAllCaps(true);setTextSize(22);setLetterSpacing(.05f);setMaxLines(1);setEllipsize(android.text.TextUtils.TruncateAt.END);
   setTextColor(Skin.inkOn(Skin.now.light));setPadding(Math.round(12*d),Math.round(5*d),Math.round(18*d),Math.round(5*d));
   if(android.os.Build.VERSION.SDK_INT>=28)setAccessibilityHeading(true);
  }
  @Override protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),cut=9*d,end=Math.min(w,getLayout().getLineWidth(0)+getPaddingLeft()+getPaddingRight());
   path.rewind();path.moveTo(0,0);path.lineTo(end,0);path.lineTo(end,h-cut);path.lineTo(end-cut,h);path.lineTo(0,h);path.close();
   paint.setColor(Skin.now.light);c.drawPath(path,paint);
   if(w-end>26*d){paint.setColor(Skin.now.accent);hatch(c,paint,end+8*d,h*.22f,w,h*.78f,4*d);}
   super.onDraw(c);
  }
 }
 /** Secondary line under a title, led by diamonds. */
 static final class Tagged extends TextView {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final float d;
  Tagged(Context c,String s){
   super(c);d=getResources().getDisplayMetrics().density;setText(s);setTextSize(14);setTextColor(MainActivity.MUTED);
   setPadding(Math.round(44*d),Math.round(9*d),0,Math.round(7*d));
  }
  @Override protected void onDraw(Canvas c){
   paint.setColor(Skin.now.mark);float r=4*d,y=getPaddingTop()+getLayout().getLineTop(0)+(getLayout().getLineBottom(0)-getLayout().getLineTop(0))/2f;Path k=new Path();
   for(int i=0;i<4;i++){float x=r+i*9*d;k.moveTo(x-r,y);k.lineTo(x,y-r);k.lineTo(x+r,y);k.lineTo(x,y+r);k.close();}
   c.drawPath(k,paint);super.onDraw(c);
  }
 }
}
