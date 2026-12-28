package app.cyberdeck;
import java.util.*;

/** Keysym -> GameStream mapping, and the guarantee that nothing stays pressed. */
public class StreamInputCheck {
 static class Wire implements StreamInput.Port {
  final List<String> log=new ArrayList<>();final Set<String> down=new LinkedHashSet<>();
  int failReleases;boolean dead;
  private int press(String id,boolean isDown){
   if(dead)return -2;
   if(!isDown&&failReleases>0){failReleases--;return -1;}
   if(isDown){if(!down.add(id))throw new AssertionError("repetido "+id);}else down.remove(id);
   return 0;
  }
  public int key(int vk,boolean d,int mods){int r=press("k"+Integer.toHexString(vk),d);if(r==0)log.add((d?"+":"-")+Integer.toHexString(vk)+"/"+mods);return r;}
  public int button(int b,boolean d){int r=press("b"+b,d);if(r==0)log.add((d?"+":"-")+"b"+b);return r;}
  public int text(String s){log.add("t"+s);return dead?-2:0;}
  public int scroll(int n){log.add("s"+n);return dead?-2:0;}
  public int move(int x,int y){log.add("m"+x+","+y);return dead?-2:0;}
 }
 static void eq(Object want,Object got){if(!want.equals(got))throw new AssertionError("esperado "+want+", veio "+got);}
 static String keys(int sym,boolean ctrl,boolean shift,boolean sup){Wire w=new Wire();new StreamInput(w).keys(new int[]{sym},ctrl,shift,sup);eq(0,w.down.size());return String.join(" ",w.log);}
 static String key(int sym){return keys(sym,false,false,false);}
 public static void main(String[] args){
  // letters, digits, US-position punctuation
  eq("+41/0 -41/0",key('a'));eq("+a0/1 +41/1 -41/1 -a0/0",key('A'));eq("+30/0 -30/0",key('0'));
  eq("+a0/1 +31/1 -31/1 -a0/0",key('!'));eq("+a0/1 +32/1 -32/1 -a0/0",key('@'));eq("+bf/0 -bf/0",key('/'));eq("+a0/1 +bf/1 -bf/1 -a0/0",key('?'));
  eq("+20/0 -20/0",key(' '));eq("+de/0 -de/0",key('\''));eq("+dc/0 -dc/0",key('\\'));
  // every printable ASCII char has a key
  for(int c=32;c<127;c++)if(key(c).startsWith("t")||key(c).isEmpty())throw new AssertionError("ASCII sem tecla: "+(char)c);
  // special keys
  eq("+8/0 -8/0",key(0xff08));eq("+9/0 -9/0",key(0xff09));eq("+d/0 -d/0",key(0xff0d));eq("+1b/0 -1b/0",key(0xff1b));eq("+2e/0 -2e/0",key(0xffff));
  eq("+25/0 -25/0",key(0xff51));eq("+26/0 -26/0",key(0xff52));eq("+27/0 -27/0",key(0xff53));eq("+28/0 -28/0",key(0xff54));
  eq("+24/0 -24/0",key(0xff50));eq("+23/0 -23/0",key(0xff57));eq("+21/0 -21/0",key(0xff55));eq("+22/0 -22/0",key(0xff56));eq("+2d/0 -2d/0",key(0xff63));
  for(int f=0;f<12;f++)eq("+"+Integer.toHexString(0x70+f)+"/0 -"+Integer.toHexString(0x70+f)+"/0",key(0xffbe+f));
  // Super alone, and in chords, with a balanced order
  eq("+5b/8 -5b/0",key(0xffeb));eq("+5b/8 -5b/0",keys(0xffeb,false,false,true));
  eq("+5b/8 +d/8 -d/8 -5b/0",keys(0xff0d,false,false,true));
  eq("+a2/2 +43/2 -43/2 -a2/0",keys('c',true,false,false));
  eq("+5b/8 +a2/10 +a0/11 +51/11 -51/11 -a0/10 -a2/8 -5b/0",keys('q',true,true,true));
  // Ç and accents are real ABNT2 key strokes: XTest reaches dead_acute/grave through VK_OEM_3, diaeresis on Shift+6;
  // F13 (ç) and F14 (~ ^) are guest aliases because no VK resolves to those two 'br' keys.
  eq("+7c/0 -7c/0",key('ç'));eq("+a0/1 +7c/1 -7c/1 -a0/0",key('Ç'));
  eq("+c0/0 -c0/0 +41/0 -41/0",key('á'));eq("+a0/1 +c0/1 -c0/1 -a0/0 +41/0 -41/0",key('à'));
  eq("+7d/0 -7d/0 +41/0 -41/0",key('ã'));eq("+7d/0 -7d/0 +a0/1 +4f/1 -4f/1 -a0/0",key('Õ'));
  eq("+a0/1 +7d/1 -7d/1 -a0/0 +45/0 -45/0",key('ê'));eq("+a0/1 +36/1 -36/1 -a0/0 +55/0 -55/0",key('ü'));
  // standalone accents: dead key then space
  eq("+7d/0 -7d/0 +20/0 -20/0",key('~'));eq("+a0/1 +7d/1 -7d/1 -a0/0 +20/0 -20/0",key('^'));
  eq("+a0/1 +c0/1 -c0/1 -a0/0 +20/0 -20/0",key('`'));eq("+c0/0 -c0/0 +20/0 -20/0",key('´'));eq("+a0/1 +36/1 -36/1 -a0/0 +20/0 -20/0",key('¨'));
  for(int c:"ªº°§£¢¬".codePoints().toArray())if(key(c).isEmpty()||key(c).contains("t"))throw new AssertionError("sem tecla: "+(char)c);
  // the deck can produce every symbol it shows
  for(boolean symbols:new boolean[]{false,true})for(boolean sh:new boolean[]{false,true})for(int[] row:CompactAbnt.full(symbols,sh))for(int c:row)
   if(c>=0&&key(c).isEmpty())throw new AssertionError("tecla do deck sem envio: "+(char)c);
  // chords: single strokes only, never half of a composition
  eq("+a2/2 +7c/2 -7c/2 -a2/0",keys('ç',true,false,false));eq("",keys('á',false,false,true));
  eq("",key(0x010020ac));
  // UTF-8 text events only when explicitly selected (the probe compares both)
  Wire t=new Wire();StreamInput text=new StreamInput(t,true);text.keys(new int[]{'ç','a',0x010020ac},false,false,false);eq("[tç, +41/0, -41/0, t€]",t.log.toString());
  t.log.clear();text.keys(new int[]{'á'},true,false,false);eq("[]",t.log.toString());
  // unknown function keysyms are ignored
  eq("",key(0xfe03));
  // buttons: deck masks 1,2,4 -> left, middle, right
  Wire w=new Wire();StreamInput in=new StreamInput(w);in.click(1);in.click(2);in.click(4);
  eq("[+b1, -b1, +b2, -b2, +b3, -b3]",w.log.toString());
  try{in.click(3);throw new AssertionError("botão inválido aceito");}catch(IllegalArgumentException expected){}
  // relative motion keeps fractions, splits large deltas
  w.log.clear();in.move(.6,0);in.move(.6,0);in.move(0,0);eq("[m1,0]",w.log.toString());
  w.log.clear();in.move(40000,-40000);int x=0,y=0;for(String s:w.log){String[] p=s.substring(1).split(",");x+=Integer.parseInt(p[0]);y+=Integer.parseInt(p[1]);if(Math.abs(Integer.parseInt(p[0]))>32767)throw new AssertionError(s);}
  eq(40000,x);eq(-40000,y);
  // wheel: whole clicks, bounded, and never with a key still down
  w.log.clear();in.scroll(0);in.scroll(2);in.scroll(-99);eq("[s2, s-10]",w.log.toString());
  // a release rejected by a full queue is retried before the next event and on close
  w=new Wire();in=new StreamInput(w);w.failReleases=2;in.keys(new int[]{0xff0d},false,false,true);eq(2,w.down.size());
  in.move(5,0);eq(0,w.down.size());eq("m5,0",w.log.get(w.log.size()-1));
  w.failReleases=1;in.click(1);eq(1,w.down.size());in.close();eq(0,w.down.size());
  w.log.clear();in.move(9,9);in.scroll(1);in.click(1);in.keys(new int[]{'a'},true,true,true);eq("[]",w.log.toString());
  // a press refused mid-chord must still release what went down
  Wire refuse=new Wire(){public int key(int vk,boolean d,int m){return d&&vk==0x0d?-1:super.key(vk,d,m);}};
  new StreamInput(refuse).keys(new int[]{0xff0d},true,false,true);eq(0,refuse.down.size());
  // the connection vanished: do not loop or throw
  w=new Wire();in=new StreamInput(w);w.dead=true;in.keys(new int[]{'a'},true,true,true);in.close();
  System.out.println("PASS streaming: mapa de teclas, Super/Ctrl/Shift, ABNT2 com teclas mortas, três botões e nenhuma tecla presa");
 }
}
