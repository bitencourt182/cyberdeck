package app.cyberdeck;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.RippleDrawable;
import android.view.*;
import android.widget.*;

/** Cyberdeck base, opened flat like a notebook: hinge, keyboard, then a centred touchpad. Nothing covers the framebuffer. */
final class NotebookDeck extends LinearLayout {
 interface Input {void move(float dx,float dy);void click(int button);void scroll(int clicks);void keys(int[] symbols,boolean ctrl,boolean shift,boolean superKey);}
 private static final int KEY=0,PAD=1,MOD=2,HOT=3,GO=4;
 private static final int HOME=0xff50,END=0xff57;
 final Input input;private final Skin skin=Skin.now;
 final LinearLayout keyboard,palm;
 /** The same keyboard in two parts, for landscape. The owner places them; layers and modifiers are shared. */
 final Half left,right;private boolean split;
 final AbntKeyboard compose=new AbntKeyboard();
 int layer=CompactAbnt.LETTERS;
 boolean shift,ctrl,superKey;
 NotebookDeck(Context c,Input input){
  super(c);this.input=input;setOrientation(VERTICAL);setBackgroundColor(skin.casing);
  addView(new Hinge(c,skin),new LayoutParams(-1,dp(22)));
  keyboard=new LinearLayout(c);keyboard.setOrientation(VERTICAL);keyboard.setPadding(dp(2),dp(2),dp(2),dp(2));keyboard.setBackground(plate(Skin.tone(skin.casing,-.75f),Skin.tone(skin.casing,-.75f),skin.line(),8));
  LayoutParams well=new LayoutParams(-1,0);well.setMargins(dp(3),dp(3),dp(3),0);addView(keyboard,well);
  palm=new LinearLayout(c);palm.setBackground(new Chassis(getResources().getDisplayMetrics().density,true));palm.setGravity(Gravity.CENTER_HORIZONTAL);palm.setWeightSum(1);palm.setPadding(0,dp(8),0,dp(10));addView(palm,new LayoutParams(-1,0,1));
  left=new Half(c);right=new Half(c);
  TextView plate=new TextView(c);plate.setText("CYBERDECK");plate.setTextColor(skin.pale()?skin.keyInk:skin.mark);plate.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,12);plate.setLetterSpacing(.3f);plate.setGravity(Gravity.CENTER);plate.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);left.top.addView(plate,new LayoutParams(-1,-1));
  Wheel wheel=wheel();LayoutParams knob=new LayoutParams(dp(84),-1);knob.setMargins(0,dp(5),0,dp(3));right.top.addView(wheel,knob);
  drawKeyboard();drawPad();
 }
 void setSplit(boolean on){if(split==on)return;split=on;drawKeyboard();}
 /** One side of the split keyboard: a strip above, keys below within thumb reach. */
 final class Half extends LinearLayout {
  final LinearLayout top,keys;
  Half(Context c){
   super(c);setOrientation(VERTICAL);setBackgroundColor(skin.casing);
   top=new LinearLayout(c);top.setGravity(Gravity.CENTER);addView(top,new LayoutParams(-1,0,1));
   keys=new LinearLayout(c);keys.setOrientation(VERTICAL);keys.setPadding(dp(2),dp(2),dp(2),dp(2));keys.setBackground(plate(Skin.tone(skin.casing,-.75f),Skin.tone(skin.casing,-.75f),skin.line(),8));
   LayoutParams lp=new LayoutParams(-1,0);lp.setMargins(dp(3),0,dp(3),dp(3));addView(keys,lp);
  }
  @Override protected void onMeasure(int w,int h){keys.getLayoutParams().height=Math.max(0,Math.min(dp(290),MeasureSpec.getSize(h)-dp(40)));super.onMeasure(w,h);}
 }
 /** Keys stay close to square: rows are capped and the palm rest takes the remaining height. */
 static int keyboardHeight(int deck,int max){return Math.max(0,Math.min(max,deck/2));}
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  keyboard.getLayoutParams().height=keyboardHeight(MeasureSpec.getSize(heightSpec),dp(236));
  super.onMeasure(widthSpec,heightSpec);
 }
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 void drawPad(){
  LinearLayout side=new LinearLayout(getContext());side.setOrientation(VERTICAL);
  palm.addView(side,new LayoutParams(0,-1,.78f));
  LinearLayout clicks=new LinearLayout(getContext());side.addView(clicks,new LayoutParams(-1,dp(44)));
  keycap(clicks,"","Clique esquerdo",1,false,PAD,()->input.click(1));
  Wheel wheel=wheel();
  LayoutParams middle=new LayoutParams(0,-1,.8f);middle.setMargins(dp(1),dp(1),dp(1),dp(1));clicks.addView(wheel,middle);
  keycap(clicks,"","Clique direito",1,false,PAD,()->input.click(4));
  View pad=new Pad(getContext(),skin);pad.setContentDescription("Touchpad. Toque para clique esquerdo.");
  pad.setBackground(plate(Skin.tone(skin.casing,.05f),Skin.tone(skin.casing,-.08f),skin.line(),14));
  LayoutParams space=new LayoutParams(-1,0,1);space.setMargins(dp(1),dp(3),dp(1),dp(1));side.addView(pad,space);
  pointer(pad);
 }
 private Wheel wheel(){Wheel w=new Wheel(getContext(),skin);w.setBackground(plate(Skin.tone(skin.casing,-.7f),Skin.tone(skin.casing,-.75f),skin.line(),5));scroller(w);return w;}
 /** Drag moves the page with the finger, one wheel click per step; the drag may leave the wheel. A tap is still a middle click. */
 void scroller(Wheel wheel){
  wheel.setContentDescription("Rolagem. Deslize para cima ou para baixo. Toque para clique do meio.");
  wheel.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);input.click(2);});
  wheel.setOnTouchListener(new OnTouchListener(){
   float y,rest,distance;boolean active;final float step=dp(18);
   public boolean onTouch(View v,MotionEvent e){switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:y=e.getY();rest=distance=0;active=true;break;
    case MotionEvent.ACTION_POINTER_DOWN:case MotionEvent.ACTION_CANCEL:active=false;break;
    case MotionEvent.ACTION_MOVE:if(active){
     float dy=e.getY()-y;y=e.getY();distance+=Math.abs(dy);rest+=dy;wheel.turn(dy);int clicks=(int)(rest/step);
     if(clicks!=0){rest-=clicks*step;v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);input.scroll(clicks);}
    }break;
    case MotionEvent.ACTION_UP:if(active&&distance<=ViewConfiguration.get(getContext()).getScaledTouchSlop())v.performClick();active=false;break;
   }return true;}
  });
 }
 void pointer(View target){
  target.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);input.click(1);});
  target.setOnTouchListener(new OnTouchListener(){
   float x,y,distance;boolean active;
   public boolean onTouch(View v,MotionEvent e){float nextX=e.getX(),nextY=e.getY();switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:x=nextX;y=nextY;distance=0;active=true;v.setPressed(true);break;
    case MotionEvent.ACTION_POINTER_DOWN:case MotionEvent.ACTION_CANCEL:active=false;v.setPressed(false);break;
    case MotionEvent.ACTION_MOVE:if(active){float dx=nextX-x,dy=nextY-y;distance+=Math.hypot(dx,dy);input.move(dx,dy);x=nextX;y=nextY;}break;
    case MotionEvent.ACTION_UP:if(active&&distance<=ViewConfiguration.get(getContext()).getScaledTouchSlop())v.performClick();active=false;v.setPressed(false);break;
   }return true;}
  });
 }
 Plate plate(int top,int bottom,int edge,int cut){return new Plate(getResources().getDisplayMetrics().density,top,bottom,edge,cut);}
 void drawKeyboard(){
  if(split){drawHalves();return;}
  keyboard.removeAllViews();
  LinearLayout top=row(keyboard,.72f);
  int[] nav={AbntKeyboard.ESC,AbntKeyboard.TAB,HOME,END,AbntKeyboard.LEFT,AbntKeyboard.UP,AbntKeyboard.DOWN,AbntKeyboard.RIGHT,AbntKeyboard.DEL};
  for(int k:nav)keycap(top,k==HOME?"Home":k==END?"End":CompactAbnt.label(k),null,1,false,k==AbntKeyboard.ESC?HOT:MOD,()->send(k));
  int[][] rows=CompactAbnt.rows(layer,shift);
  for(int r=0;r<rows.length;r++){
   LinearLayout keys=row(keyboard,1);
   if(r==2)shiftKey(keys,1.45f);
   for(int c:rows[r])keycap(keys,CompactAbnt.label(c),null,1,false,KEY,()->send(c));
   if(r==2)backKey(keys,1.45f);
  }
  LinearLayout bottom=row(keyboard,1);modifiers(bottom,1.1f,1.35f);
  space(bottom,3.1f);enter(bottom,1.6f);
 }
 private static final int[] NAV_LEFT={AbntKeyboard.ESC,AbntKeyboard.TAB,HOME,END,AbntKeyboard.DEL},NAV_RIGHT={AbntKeyboard.LEFT,AbntKeyboard.UP,AbntKeyboard.DOWN,AbntKeyboard.RIGHT};
 /** Five columns a side. There is height to spare, so digits get their own row. */
 private void drawHalves(){
  left.keys.removeAllViews();right.keys.removeAllViews();
  LinearLayout l=row(left.keys,.8f),r=row(right.keys,.8f);
  for(int k:NAV_LEFT)symbol(l,k,k==AbntKeyboard.ESC?HOT:MOD);
  for(int k:NAV_RIGHT)symbol(r,k,MOD);
  backKey(r,1);
  half(CompactAbnt.rows(CompactAbnt.NUMBERS,(layer==CompactAbnt.NUMBERS)!=shift)[0]);
  int[][] rows=CompactAbnt.rows(layer,shift);half(rows[0]);half(rows[1]);
  l=row(left.keys,1);r=row(right.keys,1);shiftKey(l,1);
  for(int i=0;i<rows[2].length;i++)symbol(i<4?l:r,rows[2][i],KEY);
  symbol(r,shift?'<':',',KEY);symbol(r,shift?'>':'.',KEY);
  l=row(left.keys,1);r=row(right.keys,1);modifiers(l,1,1.3f);space(l,1.2f);space(r,3);enter(r,2);
 }
 private void half(int[] ten){LinearLayout l=row(left.keys,1),r=row(right.keys,1);for(int i=0;i<ten.length;i++)symbol(i<5?l:r,ten[i],KEY);}
 private void symbol(LinearLayout row,int k,int kind){
  Button b=keycap(row,k==HOME?"Home":k==END?"End":CompactAbnt.label(k),null,1,false,kind,()->send(k));
  if(k==HOME)b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,10); // the widest legend on a one-unit key
 }
 private void shiftKey(LinearLayout row,float weight){keycap(row,layer==CompactAbnt.NUMBERS?"#+=":"⇧",layer==CompactAbnt.NUMBERS?"Mais símbolos":"Shift",weight,shift,MOD,()->{shift=!shift;drawKeyboard();});}
 private void backKey(LinearLayout row,float weight){keycap(row,"⌫","Backspace",weight,false,MOD,()->send(AbntKeyboard.BACK));}
 private void space(LinearLayout row,float weight){keycap(row,"","Espaço",weight,false,KEY,()->send(' '));}
 private void enter(LinearLayout row,float weight){keycap(row,"Enter",null,weight,false,GO,()->send(AbntKeyboard.ENTER));}
 private void modifiers(LinearLayout bottom,float weight,float wide){
  keycap(bottom,layer==CompactAbnt.NUMBERS?"ABC":"123","Alternar números e símbolos",weight,layer==CompactAbnt.NUMBERS,MOD,()->switchLayer(CompactAbnt.NUMBERS));
  keycap(bottom,layer==CompactAbnt.ACCENTS?"ABC":"´~","Alternar acentos",weight,layer==CompactAbnt.ACCENTS,MOD,()->switchLayer(CompactAbnt.ACCENTS));
  keycap(bottom,"Ctrl","Control",weight,ctrl,MOD,()->{ctrl=!ctrl;drawKeyboard();});
  Button win=keycap(bottom,"Super","Super. Toque e depois pressione a tecla do atalho. Segure para enviar Super sozinha.",wide,superKey,MOD,()->{superKey=!superKey;drawKeyboard();});
  win.setOnLongClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);superKey=false;compose.clear();send(0xffeb);drawKeyboard();return true;});
 }
 void switchLayer(int next){layer=layer==next?CompactAbnt.LETTERS:next;shift=false;compose.clear();drawKeyboard();}
 void send(int symbol){
  if(symbol<0){
   compose.press(symbol);layer=CompactAbnt.LETTERS;shift=false;drawKeyboard();return;
  }
  boolean physicalShift=shift&&(ctrl||superKey||symbol>=0xff00);
  int sent=physicalShift&&Character.isUpperCase(symbol)?Character.toLowerCase(symbol):symbol;
  if(ctrl||superKey)compose.clear();
  int[] keys=compose.press(sent);
  if(keys.length>0)input.keys(keys,ctrl,physicalShift,superKey);
  if(shift||ctrl||superKey){shift=ctrl=superKey=false;drawKeyboard();}
 }
 LinearLayout row(LinearLayout parent,float weight){LinearLayout r=new LinearLayout(getContext());r.setBaselineAligned(false);parent.addView(r,new LayoutParams(-1,0,weight));return r;}
 Button keycap(LinearLayout row,String label,String description,float weight,boolean on,int kind,Runnable action){
  Button b=new Button(getContext());b.setText(label);if(description!=null)b.setContentDescription(description);
  b.setAllCaps(false);b.setStateListAnimator(null);b.setMaxLines(1);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(false);
  if(android.os.Build.VERSION.SDK_INT>=28)b.setFallbackLineSpacing(false); // arrows come from a taller system font
  // Legends are sized in dp: a large system font must not clip inside a fixed key.
  b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,label.length()>3?12:label.length()>1?13:17);
  b.setPadding(0,0,0,0);b.setMinimumWidth(0);b.setMinWidth(0);b.setMinimumHeight(0);b.setMinHeight(0);
  // Two-tone caps: letters, modifiers, one hot Esc and one accent Enter.
  int face=on?skin.light:kind==HOT?skin.hot:kind==GO?skin.accent:kind==MOD?skin.mod:skin.key;
  int ink=on||kind==HOT||kind==GO?Skin.inkOn(face):kind==MOD?skin.modInk:skin.keyInk;b.setTextColor(ink);
  if(Skin.luminance(face)<.1)b.setShadowLayer(dp(2),0,0,ink&0xffffff|0x70000000); // backlight only where the cap is dark
  Plate cap=plate(Skin.tone(face,.05f),Skin.tone(face,-.2f),Skin.luminance(face)<.1?Skin.tone(face,.16f):Skin.tone(face,.35f),4);
  b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x60ffffff),cap,null));
  LayoutParams lp=new LayoutParams(0,-1,weight);lp.setMargins(dp(1),dp(1),dp(1),dp(1));row.addView(b,lp);
  b.setOnClickListener(v->{v.performHapticFeedback(kind==PAD?HapticFeedbackConstants.VIRTUAL_KEY:HapticFeedbackConstants.KEYBOARD_TAP);action.run();});return b;
 }
 /** Ribbed scroll wheel; the ribs follow the finger. */
 private static final class Wheel extends View {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final Skin skin;private float offset;
  Wheel(Context c,Skin skin){super(c);this.skin=skin;}
  void turn(float dy){offset+=dy;invalidate();}
  @Override protected void onDraw(Canvas c){
   float d=getResources().getDisplayMetrics().density,gap=7*d,h=getHeight(),w=getWidth(),first=((offset%gap)+gap)%gap;
   paint.setStrokeWidth(2*d);paint.setStrokeCap(Paint.Cap.ROUND);
   for(float y=first;y<h;y+=gap){
    if(y<5*d||y>h-5*d)continue;
    float edge=1-Math.abs(2*y/h-1);paint.setColor(skin.pale()?skin.light:skin.accent);paint.setAlpha((int)(60+195*edge));
    c.drawLine(w*.3f,y,w*.7f,y,paint);
   }
  }
 }
 /** Touchpad with viewfinder marks, so its reach is visible on a dark case. */
 private static final class Pad extends View {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Skin skin;Pad(Context c,Skin skin){super(c);this.skin=skin;}
  @Override protected void onDraw(Canvas c){
   float d=getResources().getDisplayMetrics().density,w=getWidth(),h=getHeight(),m=18*d,l=14*d,x=w/2,y=h/2;
   paint.setStrokeWidth(1.5f*d);paint.setColor(skin.engraving());
   for(int sx=-1;sx<=1;sx+=2)for(int sy=-1;sy<=1;sy+=2){float cx=x+sx*(w/2-m),cy=y+sy*(h/2-m);c.drawLine(cx,cy,cx-sx*l,cy,paint);c.drawLine(cx,cy,cx,cy-sy*l,paint);}
   c.drawLine(x-l/2,y,x+l/2,y,paint);c.drawLine(x,y-l/2,x,y+l/2,paint);
   c.drawLine(x,m-l/2,x,m+l/2,paint);c.drawLine(x,h-m-l/2,x,h-m+l/2,paint);c.drawLine(m-l/2,y,m+l/2,y,paint);c.drawLine(w-m-l/2,y,w-m+l/2,y,paint);
  }
 }
 /** Spine between the halves: two barrels, with the nameplate and warning stripes between them. */
 private static final class Hinge extends View {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path stripe=new Path();
  private final Skin skin;Hinge(Context c,Skin skin){super(c);this.skin=skin;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  @Override protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),d=getResources().getDisplayMetrics().density,top=h*.16f,low=h*.9f;
   paint.setColor(0xff000000);c.drawRect(0,0,w,h,paint);
   paint.setColor(skin.line());c.drawRect(0,h-d,w,h,paint);
   paint.setShader(new LinearGradient(0,top,0,low,new int[]{Skin.tone(skin.casing,-.2f),Skin.tone(skin.casing,.36f),Skin.tone(skin.casing,-.1f)},new float[]{0,.4f,1},Shader.TileMode.CLAMP));
   for(float x:new float[]{w*.05f,w*.77f})c.drawRoundRect(x,top,x+w*.18f,low,2*d,2*d,paint);
   paint.setShader(null);paint.setTypeface(getResources().getFont(R.font.chakra_petch));paint.setTextSize(11*d);paint.setLetterSpacing(.3f);
   String name="CYBERDECK";float tw=paint.measureText(name),base=(top+low)/2-(paint.ascent()+paint.descent())/2,from=w/2-tw/2;
   paint.setColor(skin.mark);c.drawText(name,from,base,paint);
   for(float x:new float[]{w*.25f,w*.75f-4*8*d})if(x+4*8*d<from||x>from+tw)for(int i=0;i<3;i++){
    float a=x+4*d+i*8*d;stripe.rewind();stripe.moveTo(a+4*d,top+3*d);stripe.lineTo(a+8*d,top+3*d);stripe.lineTo(a+4*d,low-3*d);stripe.lineTo(a,low-3*d);stripe.close();c.drawPath(stripe,paint);
   }
  }
 }
}
