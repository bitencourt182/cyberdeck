package app.cyberdeck;
final class PadCursor {
 private int w,h; private double x,y,restX,restY;
 synchronized void size(int w,int h){if(this.w!=w||this.h!=h){this.w=w;this.h=h;x=w/2;y=h/2;}}
 synchronized void move(double dx,double dy){x=Math.max(0,Math.min(w-1,x+dx));y=Math.max(0,Math.min(h-1,y+dy));}
 synchronized int x(){return (int)Math.round(x);} synchronized int y(){return (int)Math.round(y);}
 /** Whole pixels to send as a relative motion; fractions stay for the next call. Unbounded: the host owns the pointer. */
 synchronized int[] step(double dx,double dy){restX+=dx;restY+=dy;int ix=(int)restX,iy=(int)restY;restX-=ix;restY-=iy;return new int[]{ix,iy};}
}
