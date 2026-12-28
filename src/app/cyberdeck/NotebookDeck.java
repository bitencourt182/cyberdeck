package app.cyberdeck;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.RippleDrawable;
import android.view.*;
import android.widget.*;

/** Cyberdeck base, opened flat like a notebook: hinge, keyboard, then the palm rest. The remote screen is the touchpad (ScreenPad). Nothing covers the framebuffer. */
final class NotebookDeck extends LinearLayout {
 interface Input {void move(float dx,float dy);void click(int button);void scroll(int clicks);void keys(int[] symbols,boolean ctrl,boolean shift,boolean superKey);}
 private static final int KEY=0,MOD=1,HOT=2,GO=3;
 private static final int GAP=4; // dp above and below each portrait key: touchable, not drawn
 private static final int HOME=0xff50,END=0xff57;
 final Input input;private final Skin skin=Skin.now;
 final LinearLayout keyboard;final View palm;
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
  palm=new View(c);palm.setBackground(new Chassis(getResources().getDisplayMetrics().density,true));addView(palm,new LayoutParams(-1,0,1));
  left=new Half(c);right=new Half(c);
  TextView plate=new TextView(c);plate.setText("CYBERDECK");plate.setTextColor(skin.pale()?skin.keyInk:skin.mark);plate.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,12);plate.setLetterSpacing(.3f);plate.setGravity(Gravity.CENTER);plate.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);left.top.addView(plate,new LayoutParams(-1,-1));
  drawKeyboard();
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
 /** Six rows of square keys, ten to a row, with a gap between rows that still belongs to the keys. The palm rest takes the remaining height. */
 static int keyboardHeight(int width,float density){return Math.round(Math.min(440*density,((width-10*density)/10+2*GAP*density)*6+4*density));}
 /** Height the hinge and the keyboard need; the screen may use the rest. */
 static int wanted(int width,float density){return keyboardHeight(width,density)+Math.round(28*density);}
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  keyboard.getLayoutParams().height=Math.max(0,Math.min(keyboardHeight(MeasureSpec.getSize(widthSpec),getResources().getDisplayMetrics().density),MeasureSpec.getSize(heightSpec)-dp(28)));
  super.onMeasure(widthSpec,heightSpec);
 }
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 Plate plate(int top,int bottom,int edge,int cut){return new Plate(getResources().getDisplayMetrics().density,top,bottom,edge,cut);}
 void drawKeyboard(){
  if(split){drawHalves();return;}
  keyboard.removeAllViews();
  boolean symbols=layer==CompactAbnt.NUMBERS;
  LinearLayout top=row(keyboard,1);
  int[] nav={AbntKeyboard.ESC,AbntKeyboard.TAB,AbntKeyboard.LEFT,AbntKeyboard.UP,AbntKeyboard.DOWN,AbntKeyboard.RIGHT,symbols?HOME:shift?AbntKeyboard.GRAVE:AbntKeyboard.ACUTE,symbols?END:shift?AbntKeyboard.CIRCUMFLEX:AbntKeyboard.TILDE,AbntKeyboard.DEL};
  for(int k:nav)symbol(top,k,k==AbntKeyboard.ESC?HOT:k<0?KEY:MOD);
  backKey(top,1);
  int[][] rows=CompactAbnt.full(symbols,shift);
  for(int r=0;r<rows.length;r++){
   LinearLayout keys=row(keyboard,1);
   if(r==3)keycap(keys,"⇧","Shift",1,shift,MOD,()->{shift=!shift;drawKeyboard();});
   for(int k:rows[r])symbol(keys,k,KEY);
  }
  LinearLayout bottom=row(keyboard,1);
  keycap(bottom,symbols?"ABC":"#+=","Alternar letras e símbolos",1.2f,symbols,MOD,()->switchLayer(CompactAbnt.NUMBERS));
  control(bottom,1.2f);superKey(bottom,1.5f);space(bottom,2.3f);
  symbol(bottom,shift?'_':'-',KEY);symbol(bottom,shift?'?':'/',KEY);enter(bottom,1.8f);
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
  Button b=keycap(row,k==HOME?"Home":k==END?"End":CompactAbnt.label(k),null,1,k<0&&k==compose.pending(),kind,()->send(k)); // an accent stays lit until its letter
  if(k==HOME)b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,10); // the widest legend on a one-unit key
 }
 private void shiftKey(LinearLayout row,float weight){keycap(row,layer==CompactAbnt.NUMBERS?"#+=":"⇧",layer==CompactAbnt.NUMBERS?"Mais símbolos":"Shift",weight,shift,MOD,()->{shift=!shift;drawKeyboard();});}
 private void backKey(LinearLayout row,float weight){keycap(row,"⌫","Backspace",weight,false,MOD,()->send(AbntKeyboard.BACK));}
 private void space(LinearLayout row,float weight){keycap(row,"","Espaço",weight,false,KEY,()->send(' '));}
 private void enter(LinearLayout row,float weight){keycap(row,"Enter",null,weight,false,GO,()->send(AbntKeyboard.ENTER));}
 private void modifiers(LinearLayout bottom,float weight,float wide){
  keycap(bottom,layer==CompactAbnt.NUMBERS?"ABC":"123","Alternar números e símbolos",weight,layer==CompactAbnt.NUMBERS,MOD,()->switchLayer(CompactAbnt.NUMBERS));
  keycap(bottom,layer==CompactAbnt.ACCENTS?"ABC":"´~","Alternar acentos",weight,layer==CompactAbnt.ACCENTS,MOD,()->switchLayer(CompactAbnt.ACCENTS));
  control(bottom,weight);superKey(bottom,wide);
 }
 private void control(LinearLayout bottom,float weight){keycap(bottom,"Ctrl","Control",weight,ctrl,MOD,()->{ctrl=!ctrl;drawKeyboard();});}
 private void superKey(LinearLayout bottom,float wide){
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
  boolean accent=compose.pending()!=0;
  if(ctrl||superKey)compose.clear();
  int[] keys=compose.press(sent);
  if(keys.length>0)input.keys(keys,ctrl,physicalShift,superKey);
  if(accent||shift||ctrl||superKey){shift=ctrl=superKey=false;drawKeyboard();}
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
  RippleDrawable pressable=new RippleDrawable(ColorStateList.valueOf(0x60ffffff),cap,null);
  b.setBackground(split?pressable:new android.graphics.drawable.InsetDrawable(pressable,0,dp(GAP),0,dp(GAP)));b.setPadding(0,0,0,0);
  LayoutParams lp=new LayoutParams(0,-1,weight);lp.setMargins(dp(1),dp(1),dp(1),dp(1));row.addView(b,lp);
  b.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);action.run();});return b;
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
