package app.pocket;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.*;
import android.widget.*;

/** Lower half of the remote notebook. Controls never cover the framebuffer. */
final class NotebookDeck extends LinearLayout {
 interface Input {void move(float dx,float dy);void click(int button);void keys(int[] symbols,boolean ctrl,boolean shift,boolean superKey);}
 final Input input;
 final Button toggle;
 final LinearLayout area;
 final AbntKeyboard compose=new AbntKeyboard();
 int layer=CompactAbnt.LETTERS;
 boolean keyboard,shift,ctrl,superKey;
 NotebookDeck(Context c,Input input){
  super(c);this.input=input;setOrientation(VERTICAL);setBackgroundColor(MainActivity.PANEL);
  toggle=new Button(c);toggle.setTextColor(0xffe6e9f0);toggle.setBackground(new RippleDrawable(ColorStateList.valueOf(0x38ffffff),face(0xff1a1c20,0xff333640,6),null));addView(toggle,new LayoutParams(-1,dp(48)));
  area=new LinearLayout(c);area.setOrientation(VERTICAL);addView(area,new LayoutParams(-1,0,1));
  toggle.setOnClickListener(v->{keyboard=!keyboard;shift=ctrl=superKey=false;layer=CompactAbnt.LETTERS;compose.clear();render();});render();
 }
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 void render(){
  area.removeAllViews();toggle.setText(keyboard?"Teclado ABNT2  ·  Mudar para touchpad":"Touchpad  ·  Mudar para teclado");
  if(keyboard)drawKeyboard();else drawPad();
 }
 void drawPad(){
  LinearLayout clicks=new LinearLayout(getContext());clicks.setPadding(dp(8),dp(3),dp(8),dp(3));
  area.addView(clicks,new LayoutParams(-1,dp(49)));
  keycap(clicks,"Esquerdo","Clique esquerdo",1,false,()->input.click(1));
  keycap(clicks,"•••","Clique do meio",.65f,false,()->input.click(2));
  keycap(clicks,"Direito","Clique direito",1,false,()->input.click(4));
  TextView pad=new TextView(getContext());pad.setGravity(Gravity.CENTER);pad.setText("Deslize para mover o ponteiro");
  pad.setTextSize(13);pad.setTextColor(0xff9b9da3);pad.setContentDescription("Touchpad. Toque para clique esquerdo.");
  pad.setBackground(face(0xff151619,0xff303238,10));
  LayoutParams space=new LayoutParams(-1,0,1);space.setMargins(dp(9),dp(2),dp(9),dp(8));area.addView(pad,space);
  pointer(pad);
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
  int[][] rows=CompactAbnt.rows(layer,shift);
  for(int r=0;r<rows.length;r++){
   LinearLayout keys=row();
   if(r==2)keycap(keys,layer==CompactAbnt.NUMBERS?"#+=":"⇧",layer==CompactAbnt.NUMBERS?"Mais símbolos":"Shift",1.45f,shift,()->{shift=!shift;render();});
   for(int c:rows[r])keycap(keys,CompactAbnt.label(c),null,1,false,()->send(c));
   if(r==2)keycap(keys,"⌫","Backspace",1.45f,false,()->send(AbntKeyboard.BACK));
  }
  LinearLayout bottom=row();
  keycap(bottom,layer==CompactAbnt.NUMBERS?"ABC":"123","Alternar números e símbolos",1.2f,layer==CompactAbnt.NUMBERS,()->switchLayer(CompactAbnt.NUMBERS));
  keycap(bottom,layer==CompactAbnt.ACCENTS?"ABC":"´~","Alternar acentos e navegação",1.1f,layer==CompactAbnt.ACCENTS,()->switchLayer(CompactAbnt.ACCENTS));
  keycap(bottom,"Ctrl","Control",1.1f,ctrl,()->{ctrl=!ctrl;render();});
  Button win=keycap(bottom,"Super","Super. Toque e depois pressione a tecla do atalho. Segure para enviar Super sozinha.",1.35f,superKey,()->{superKey=!superKey;render();});
  win.setOnLongClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);superKey=false;compose.clear();send(0xffeb);render();return true;});
  keycap(bottom,"Espaço",null,2.6f,false,()->send(' '));
  keycap(bottom,"Enter",null,1.45f,false,()->send(AbntKeyboard.ENTER));
 }
 void switchLayer(int next){layer=layer==next?CompactAbnt.LETTERS:next;shift=false;compose.clear();render();}
 void send(int symbol){
  if(symbol<0){
   compose.press(symbol);layer=CompactAbnt.LETTERS;shift=false;render();return;
  }
  boolean physicalShift=shift&&(ctrl||superKey||symbol>=0xff00);
  int sent=physicalShift&&Character.isUpperCase(symbol)?Character.toLowerCase(symbol):symbol;
  if(ctrl||superKey)compose.clear();
  int[] keys=compose.press(sent);
  if(keys.length>0)input.keys(keys,ctrl,physicalShift,superKey);
  if(shift||ctrl||superKey){shift=ctrl=superKey=false;render();}
 }
 LinearLayout row(){LinearLayout r=new LinearLayout(getContext());r.setPadding(dp(2),0,dp(2),0);area.addView(r,new LayoutParams(-1,0,1));return r;}
 Button keycap(LinearLayout row,String label,String description,float weight,boolean on,Runnable action){
  Button b=new Button(getContext());b.setText(label);if(description!=null)b.setContentDescription(description);
  b.setSingleLine(true);b.setTextSize(keyboard?(label.length()>2?12:16):15);b.setTypeface(Typeface.MONOSPACE);b.setGravity(Gravity.CENTER);
  b.setPadding(0,0,0,0);b.setMinimumWidth(0);b.setMinWidth(0);b.setMinimumHeight(0);b.setMinHeight(0);
  b.setTextColor(on?0xffb9d7ff:0xfff0f3fa);
  if(keyboard)b.setShadowLayer(dp(2),0,0,0x809ac4ff);
  GradientDrawable square=face(on?0xff202d3d:0xff1a1c20,on?0xff6d9ede:0xff363940,keyboard?2:5);
  b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x60ffffff),square,null));
  LayoutParams lp=new LayoutParams(0,-1,weight);lp.setMargins(dp(1),dp(1),dp(1),dp(1));row.addView(b,lp);
  b.setOnClickListener(v->{v.performHapticFeedback(keyboard?HapticFeedbackConstants.KEYBOARD_TAP:HapticFeedbackConstants.VIRTUAL_KEY);action.run();});return b;
 }
}
