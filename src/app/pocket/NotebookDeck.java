package app.pocket;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.*;
import android.widget.*;

/** Base of a notebook opened flat: hinge, keyboard, then touchpad and numeric keypad. Nothing covers the framebuffer. */
final class NotebookDeck extends LinearLayout {
 interface Input {void move(float dx,float dy);void click(int button);void keys(int[] symbols,boolean ctrl,boolean shift,boolean superKey);}
 private static final int KEY=0,PAD=1,DIGIT=2;
 private static final int HOME=0xff50,END=0xff57;
 final Input input;
 final LinearLayout keyboard,palm;
 final AbntKeyboard compose=new AbntKeyboard();
 int layer=CompactAbnt.LETTERS;
 boolean shift,ctrl,superKey,numpad=true;
 NotebookDeck(Context c,Input input){
  super(c);this.input=input;setOrientation(VERTICAL);setBackgroundColor(0xff121316);
  addView(new Hinge(c),new LayoutParams(-1,dp(18)));
  keyboard=new LinearLayout(c);keyboard.setOrientation(VERTICAL);keyboard.setPadding(dp(2),dp(2),dp(2),dp(2));keyboard.setBackground(face(0xff060708,0xff24262b,6));
  LayoutParams well=new LayoutParams(-1,0);well.setMargins(dp(3),dp(3),dp(3),0);addView(keyboard,well);
  palm=new LinearLayout(c);palm.setPadding(dp(3),dp(6),dp(3),dp(6));addView(palm,new LayoutParams(-1,0,1));
  drawKeyboard();drawPalm();
 }
 /** Keys stay close to square: rows are capped and the palm rest takes the remaining height. */
 static int keyboardHeight(int deck,int max){return Math.max(0,Math.min(max,deck/2));}
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  keyboard.getLayoutParams().height=keyboardHeight(MeasureSpec.getSize(heightSpec),dp(236));
  super.onMeasure(widthSpec,heightSpec);
 }
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 void drawPalm(){
  palm.removeAllViews();drawPad();if(numpad)drawNumpad();
 }
 void drawPad(){
  LinearLayout side=new LinearLayout(getContext());side.setOrientation(VERTICAL);
  palm.addView(side,new LayoutParams(0,-1,1.25f));
  LinearLayout clicks=new LinearLayout(getContext());side.addView(clicks,new LayoutParams(-1,dp(44)));
  keycap(clicks,"","Clique esquerdo",1,false,PAD,()->input.click(1));
  keycap(clicks,"•••","Clique do meio",.6f,false,PAD,()->input.click(2)).setTextColor(0xff6d9ede);
  keycap(clicks,"","Clique direito",1,false,PAD,()->input.click(4));
  View pad=new View(getContext());pad.setContentDescription("Touchpad. Toque para clique esquerdo.");
  pad.setBackground(face(0xff191b1f,0xff34373e,8));
  LayoutParams space=new LayoutParams(-1,0,1);space.setMargins(dp(1),dp(3),dp(1),dp(1));side.addView(pad,space);
  pointer(pad);
 }
 void drawNumpad(){
  LinearLayout block=new LinearLayout(getContext());block.setOrientation(VERTICAL);block.setPadding(dp(2),dp(2),dp(2),dp(2));block.setBackground(face(0xff060708,0xff24262b,6));
  LayoutParams lp=new LayoutParams(0,-1,1);lp.setMargins(dp(5),0,0,0);palm.addView(block,lp);
  for(String line:new String[]{"/*-","789+","456=","123%"}){
   LinearLayout keys=row(block,1);
   if(line.length()==3)keycap(keys,"⌫","Backspace",1,false,KEY,()->send(AbntKeyboard.BACK));
   for(char c:line.toCharArray())keycap(keys,String.valueOf(c),null,1,false,Character.isDigit(c)?DIGIT:KEY,()->send(c));
  }
  LinearLayout last=row(block,1);
  keycap(last,"0",null,2,false,DIGIT,()->send('0'));keycap(last,",",null,1,false,KEY,()->send(','));
  keycap(last,"↵","Enter",1,false,KEY,()->send(AbntKeyboard.ENTER));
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
 GradientDrawable face(int fill,int edge,int radius){
  GradientDrawable shape=new GradientDrawable();shape.setColor(fill);shape.setCornerRadius(dp(radius));shape.setStroke(dp(1),edge);return shape;
 }
 void drawKeyboard(){
  keyboard.removeAllViews();
  LinearLayout top=row(keyboard,.72f);
  int[] nav={AbntKeyboard.ESC,AbntKeyboard.TAB,HOME,END,AbntKeyboard.LEFT,AbntKeyboard.UP,AbntKeyboard.DOWN,AbntKeyboard.RIGHT,AbntKeyboard.DEL};
  for(int k:nav)keycap(top,k==HOME?"Home":k==END?"End":CompactAbnt.label(k),null,1,false,KEY,()->send(k));
  keycap(top,"Num",numpad?"Esconder teclado numérico":"Mostrar teclado numérico",1,numpad,KEY,()->{numpad=!numpad;drawKeyboard();drawPalm();});
  int[][] rows=CompactAbnt.rows(layer,shift);
  for(int r=0;r<rows.length;r++){
   LinearLayout keys=row(keyboard,1);
   if(r==2)keycap(keys,layer==CompactAbnt.NUMBERS?"#+=":"⇧",layer==CompactAbnt.NUMBERS?"Mais símbolos":"Shift",1.45f,shift,KEY,()->{shift=!shift;drawKeyboard();});
   for(int c:rows[r])keycap(keys,CompactAbnt.label(c),null,1,false,KEY,()->send(c));
   if(r==2)keycap(keys,"⌫","Backspace",1.45f,false,KEY,()->send(AbntKeyboard.BACK));
  }
  LinearLayout bottom=row(keyboard,1);
  keycap(bottom,layer==CompactAbnt.NUMBERS?"ABC":"@#1","Alternar números e símbolos",1.1f,layer==CompactAbnt.NUMBERS,KEY,()->switchLayer(CompactAbnt.NUMBERS));
  keycap(bottom,layer==CompactAbnt.ACCENTS?"ABC":"´~","Alternar acentos",1.1f,layer==CompactAbnt.ACCENTS,KEY,()->switchLayer(CompactAbnt.ACCENTS));
  keycap(bottom,"Ctrl","Control",1.1f,ctrl,KEY,()->{ctrl=!ctrl;drawKeyboard();});
  Button win=keycap(bottom,"Super","Super. Toque e depois pressione a tecla do atalho. Segure para enviar Super sozinha.",1.35f,superKey,KEY,()->{superKey=!superKey;drawKeyboard();});
  win.setOnLongClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);superKey=false;compose.clear();send(0xffeb);drawKeyboard();return true;});
  keycap(bottom,"","Espaço",3.1f,false,KEY,()->send(' '));
  keycap(bottom,"Enter",null,1.6f,false,KEY,()->send(AbntKeyboard.ENTER));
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
  b.setAllCaps(false);b.setStateListAnimator(null);b.setMaxLines(1);b.setTypeface(Typeface.MONOSPACE);b.setGravity(Gravity.CENTER);
  // Legends are sized in dp: a large system font must not clip inside a fixed key.
  b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,label.length()>3?11:label.length()>1?12:kind==DIGIT?18:16);
  b.setPadding(0,0,0,0);b.setMinimumWidth(0);b.setMinWidth(0);b.setMinimumHeight(0);b.setMinHeight(0);
  b.setTextColor(on?0xffb9d7ff:0xfff0f3fa);b.setShadowLayer(dp(2),0,0,0x809ac4ff);
  GradientDrawable cap=face(0,on?0xff6d9ede:0xff363940,4);cap.setOrientation(GradientDrawable.Orientation.TOP_BOTTOM);
  cap.setColors(on?new int[]{0xff26374b,0xff1b2838}:new int[]{0xff22252a,0xff17191c});
  b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x60ffffff),cap,null));
  LayoutParams lp=new LayoutParams(0,-1,weight);lp.setMargins(dp(1),dp(1),dp(1),dp(1));row.addView(b,lp);
  b.setOnClickListener(v->{v.performHapticFeedback(kind==PAD?HapticFeedbackConstants.VIRTUAL_KEY:HapticFeedbackConstants.KEYBOARD_TAP);action.run();});return b;
 }
 /** Lid edge and two barrels seen from above, as on a laptop lying open at 180 degrees. */
 private static final class Hinge extends View {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  Hinge(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  @Override protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),d=getResources().getDisplayMetrics().density;
   paint.setShader(null);paint.setColor(0xff1b1d21);c.drawRect(0,0,w,h*.3f,paint);
   paint.setColor(0xff000000);c.drawRect(0,h*.3f,w,h*.86f,paint);
   paint.setColor(0xff34373e);c.drawRect(0,h*.86f,w,h*.86f+d,paint);
   paint.setShader(new LinearGradient(0,h*.2f,0,h*.95f,new int[]{0xff17181b,0xff565b64,0xff1d1f23},new float[]{0,.4f,1},Shader.TileMode.CLAMP));
   for(float x:new float[]{w*.1f,w*.68f})c.drawRoundRect(x,h*.2f,x+w*.22f,h*.95f,3*d,3*d,paint);
  }
 }
}
