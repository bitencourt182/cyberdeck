package app.cyberdeck;

import java.text.Normalizer;
import java.util.LinkedHashSet;

/**
 * Turns deck keysyms into GameStream input. Every press is paired with a release; a release the
 * core refuses (full queue) stays in {@code held} and is retried before anything else is sent.
 *
 * Virtual keys target a guest whose layout is ABNT2 ('br') behind Sunshine's XTest fallback, which
 * resolves VK -> keysym -> keycode. No VK resolves to the Ç and dead-tilde keys there, so F13..F18
 * are used as aliases set up by tools/guest-abnt2.sh.
 */
final class StreamInput {
 interface Port {
  int key(int vk,boolean down,int modifiers);
  int button(int button,boolean down);
  int move(int dx,int dy);
  int scroll(int clicks);
  int text(String utf8);
 }
 static final int SHIFT=1,CTRL=2,META=8;
 private static final int VK_SHIFT=0xa0,VK_CTRL=0xa2,VK_SUPER=0x5b,SHIFTED=0x100;
 private static final int DEAD_ACUTE=0xc0,DEAD_GRAVE=0xc0|SHIFTED,DEAD_DIAERESIS=0x36|SHIFTED,DEAD_TILDE=0x7d,DEAD_CIRCUMFLEX=0x7d|SHIFTED;
 private static final String PLAIN=";=,-./[\\]'";
 private static final int[] PLAIN_VK={0xba,0xbb,0xbc,0xbd,0xbe,0xbf,0xdb,0xdc,0xdd,0xde};
 private static final String WITH_SHIFT=":+<_>?{|}\"";
 private static final String DIGIT_SHIFT=")!@#$%\0&*(";
 private static final String ALIASES="çÇªº°§£¢¬"; // F13, F15, F16, F17, F18: base and Shift levels
 private static final int[] ALIAS_VK={0x7c,0x7c|SHIFTED,0x7e,0x7e|SHIFTED,0x7f,0x7f|SHIFTED,0x80,0x80|SHIFTED,0x81};

 private final Port port;
 private final boolean utf8;
 private final PadCursor motion=new PadCursor();
 private final LinkedHashSet<Integer> held=new LinkedHashSet<>(); // vk, or -button
 private boolean closed;

 StreamInput(Port port){this(port,false);}
 StreamInput(Port port,boolean utf8){this.port=port;this.utf8=utf8;}

 synchronized void move(double dx,double dy){
  if(closed)return;
  int[] d=motion.step(dx,dy);if(d[0]==0&&d[1]==0)return;
  releaseHeld();
  while(d[0]!=0||d[1]!=0){
   int x=Math.max(-32767,Math.min(32767,d[0])),y=Math.max(-32767,Math.min(32767,d[1]));
   port.move(x,y);d[0]-=x;d[1]-=y;
  }
 }
 /** Whole wheel clicks, positive up: the XTest fallback turns any smaller amount into a full click. */
 synchronized void scroll(int clicks){
  if(closed||clicks==0)return;
  releaseHeld();port.scroll(Math.max(-10,Math.min(10,clicks)));
 }
 /** Deck masks: 1 left, 2 middle, 4 right. */
 synchronized void click(int mask){
  int button=mask==1?1:mask==2?2:mask==4?3:0;
  if(button==0)throw new IllegalArgumentException("Botão do mouse inválido.");
  if(closed)return;
  releaseHeld();
  held.add(-button);if(port.button(button,true)!=0)held.remove(-button);
  releaseHeld();
 }
 synchronized void keys(int[] symbols,boolean ctrl,boolean shift,boolean superKey){
  if(closed)return;
  releaseHeld();
  boolean chord=ctrl||superKey;
  for(int symbol:symbols){
   int cp=(symbol&0xff000000)==0x01000000?symbol&0xffffff:symbol;
   if(cp==0xffeb){press(VK_SUPER,META);releaseHeld();continue;}
   int special=special(cp);
   int[] strokes=special!=0?new int[]{special}:cp<0xff00?strokes(cp):new int[0];
   if(utf8&&special==0&&cp>126&&cp<0xff00){if(!chord&&Character.isValidCodePoint(cp))port.text(new String(Character.toChars(cp)));continue;}
   if(chord&&strokes.length!=1)continue;
   for(int s:strokes)stroke(s&0xff,(superKey?META:0)|(ctrl?CTRL:0)|(shift||(s&SHIFTED)!=0?SHIFT:0));
  }
 }
 private void stroke(int vk,int modifiers){
  int active=0;
  try{
   if((modifiers&META)!=0)press(VK_SUPER,active|=META);
   if((modifiers&CTRL)!=0)press(VK_CTRL,active|=CTRL);
   if((modifiers&SHIFT)!=0)press(VK_SHIFT,active|=SHIFT);
   press(vk,active);
  }finally{releaseHeld();}
 }
 private void press(int vk,int modifiers){held.add(vk);if(port.key(vk,true,modifiers)!=0)held.remove(vk);}
 /** Newest first; modifiers describe what is still down after each release, except for the key itself. */
 private void releaseHeld(){
  Integer[] down=held.toArray(new Integer[0]);
  for(int i=down.length-1;i>=0;i--){
   int id=down[i],mods=0;
   for(int j=0;j<i;j++)mods|=down[j]==VK_SUPER?META:down[j]==VK_CTRL?CTRL:down[j]==VK_SHIFT?SHIFT:0;
   if((id<0?port.button(-id,false):port.key(id,false,mods))==0)held.remove(down[i]);
  }
 }
 /** Call while the connection is still up: queued releases are drained by the core when it stops. */
 synchronized void close(){if(closed)return;releaseHeld();if(!held.isEmpty())releaseHeld();closed=true;}

 private static int special(int sym){
  switch(sym){
   case 0xff08:return 0x08;case 0xff09:return 0x09;case 0xff0d:return 0x0d;case 0xff1b:return 0x1b;case 0xffff:return 0x2e;
   case 0xff50:return 0x24;case 0xff51:return 0x25;case 0xff52:return 0x26;case 0xff53:return 0x27;case 0xff54:return 0x28;
   case 0xff55:return 0x21;case 0xff56:return 0x22;case 0xff57:return 0x23;case 0xff63:return 0x2d;
   default:return sym>=0xffbe&&sym<=0xffc9?0x70+sym-0xffbe:0;
  }
 }
 private static int[] strokes(int cp){
  int one=single(cp);if(one!=0)return new int[]{one};
  switch(cp){
   case '´':return new int[]{DEAD_ACUTE,' '};case '`':return new int[]{DEAD_GRAVE,' '};case '~':return new int[]{DEAD_TILDE,' '};
   case '^':return new int[]{DEAD_CIRCUMFLEX,' '};case '¨':return new int[]{DEAD_DIAERESIS,' '};
  }
  if(!Character.isLetter(cp))return new int[0];
  String parts=Normalizer.normalize(new String(Character.toChars(cp)),Normalizer.Form.NFD);
  int base=parts.length()==2?single(parts.charAt(0)):0,dead=0;
  if(base!=0)switch(parts.charAt(1)){
   case 0x301:dead=DEAD_ACUTE;break;case 0x300:dead=DEAD_GRAVE;break;case 0x303:dead=DEAD_TILDE;break;
   case 0x302:dead=DEAD_CIRCUMFLEX;break;case 0x308:dead=DEAD_DIAERESIS;break;
  }
  return dead==0?new int[0]:new int[]{dead,base};
 }
 private static int single(int cp){
  if(cp==' '||cp>='0'&&cp<='9'||cp>='A'&&cp<='Z')return cp>='A'?cp|SHIFTED:cp;
  if(cp>='a'&&cp<='z')return cp-32;
  if(cp==0)return 0;
  int i=PLAIN.indexOf(cp);if(i>=0)return PLAIN_VK[i];
  i=WITH_SHIFT.indexOf(cp);if(i>=0)return PLAIN_VK[i]|SHIFTED;
  i=DIGIT_SHIFT.indexOf(cp);if(i>=0)return '0'+i|SHIFTED;
  i=ALIASES.indexOf(cp);return i>=0?ALIAS_VK[i]:0;
 }
}
