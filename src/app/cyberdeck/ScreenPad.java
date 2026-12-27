package app.cyberdeck;

import android.view.*;

/** Makes a view behave as a touchpad: drag moves the pointer, tap is left, hold is right, two fingers scroll. */
final class ScreenPad implements View.OnTouchListener {
 private static final int IDLE=0,TOUCH=1,MOVE=2,SCROLL=3;
 private final View view;private final NotebookDeck.Input input;private final float slop,step;
 private float x,y,rest;private int state=IDLE;
 private final Runnable hold=this::held;
 ScreenPad(View view,NotebookDeck.Input input){
  this.view=view;this.input=input;slop=ViewConfiguration.get(view.getContext()).getScaledTouchSlop();step=18*view.getResources().getDisplayMetrics().density;
  view.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);input.click(1);});
  view.setOnLongClickListener(v->{input.click(4);return true;}); // the platform adds the long-press vibration
  view.setOnTouchListener(this);
 }
 void detach(){
  view.removeCallbacks(hold);state=IDLE;view.setOnTouchListener(null);
  view.setOnClickListener(null);view.setOnLongClickListener(null);view.setClickable(false);view.setLongClickable(false);
 }
 private void held(){if(state==TOUCH){state=IDLE;view.performLongClick();}}
 private void become(int next){view.removeCallbacks(hold);state=next;}
 private static float middle(MotionEvent e){return (e.getY(0)+e.getY(1))/2;}
 @Override public boolean onTouch(View v,MotionEvent e){
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:become(TOUCH);x=e.getX();y=e.getY();v.postDelayed(hold,ViewConfiguration.getLongPressTimeout());break;
   case MotionEvent.ACTION_POINTER_DOWN:
    if(e.getPointerCount()==2&&state!=IDLE){become(SCROLL);y=middle(e);rest=0;}else become(IDLE);break;
   case MotionEvent.ACTION_MOVE:
    if(state==SCROLL){
     float now=middle(e);rest+=now-y;y=now;int clicks=(int)(rest/step);
     if(clicks!=0){rest-=clicks*step;input.scroll(clicks);}
     break;
    }
    // Finger tremor must not nudge the pointer off the target of a tap or a hold.
    if(state==TOUCH&&Math.hypot(e.getX()-x,e.getY()-y)>slop)become(MOVE);
    if(state==MOVE){input.move(e.getX()-x,e.getY()-y);x=e.getX();y=e.getY();}
    break;
   case MotionEvent.ACTION_UP:boolean tap=state==TOUCH;become(IDLE);if(tap)v.performClick();break;
   case MotionEvent.ACTION_POINTER_UP:case MotionEvent.ACTION_CANCEL:become(IDLE);break; // the finger left behind does nothing
  }
  return true;
 }
}
