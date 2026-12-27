package app.cyberdeck;

/** One cyberdeck look: every color the app draws. Widgets and dialogs take theirs from the matching Skin_* style. */
final class Skin {
 final String id,name,note;
 /** accent: borders and Enter; light: text on dark and active keys; mark: nameplate and ticks; hot: Esc. */
 final int accent,light,mark,hot,casing,page,key,keyInk,mod,modInk;
 private Skin(String id,String name,String note,int accent,int light,int mark,int hot,int casing,int page,int key,int keyInk,int mod,int modInk){
  this.id=id;this.name=name;this.note=note;this.accent=accent;this.light=light;this.mark=mark;this.hot=hot;this.casing=casing;this.page=page;this.key=key;this.keyInk=keyInk;this.mod=mod;this.modInk=modInk;
 }
 static final Skin[] ALL={
  new Skin("grafite","Grafite","Metal escuro, azul e âmbar",0xff3b82f6,0xffa9c8ff,0xffffb020,0xfff5a623,0xff131518,0xff0b0c0e,0xff1f2226,0xfff0f3fa,0xff141c29,0xffa9c8ff),
  new Skin("fosforo","Fósforo","Monitor verde de laboratório",0xff2fbf5b,0xff9df5b0,0xffd8f25a,0xffd8f25a,0xff0f1711,0xff070c08,0xff18261c,0xffc8ffd2,0xff0e1911,0xff5fe07f),
  new Skin("ambar","Brasa","Âmbar quente, Esc vermelho",0xffd98324,0xffffcf8a,0xffff7a4d,0xffff6a3d,0xff1c1410,0xff100b08,0xff2d2018,0xffffd9a0,0xff1c130d,0xfff0a350),
  new Skin("oliva","Campanha","Verde militar, teclas areia",0xffa9b86e,0xffe6dfb8,0xffff8a2a,0xffff7a1f,0xff3a4030,0xff12140e,0xffc9bf9f,0xff1a1c14,0xff50573f,0xfff4eed8),
  new Skin("bege","Oitentista","Plástico bege de PC antigo",0xff3d9a90,0xffbfe3dc,0xffff7458,0xffc8442f,0xffc9bfa8,0xff14120e,0xffece5d3,0xff26221b,0xffb8ad96,0xff1f1b14),
  new Skin("neon","Neon","Roxo, magenta e ciano",0xffff4da3,0xffffb8dc,0xff37e6f5,0xff37e6f5,0xff17122a,0xff0c0916,0xff281e45,0xfff3ecff,0xff181230,0xff5ff0ff),
  // Palette from folke/tokyonight.nvim, "night" variant
  new Skin("tokyo","Tokyo Night","Azul noturno, lilás e coral",0xff7aa2f7,0xffc0caf5,0xffbb9af7,0xfff7768e,0xff1a1b26,0xff16161e,0xff292e42,0xffc0caf5,0xff1f2335,0xffbb9af7),
  new Skin("preto","All Black","Preto total, letras claras",0xff6e6e6e,0xffd6d6d6,0xff9a9a9a,0xff3a3a3a,0xff000000,0xff000000,0xff0a0a0a,0xffe8e8e8,0xff000000,0xff9a9a9a)
 };
 static volatile Skin now=ALL[0];
 static Skin find(String id){for(Skin s:ALL)if(s.id.equals(id))return s;return ALL[0];}
 /** Mixes toward white (positive) or black (negative). */
 static int tone(int c,float by){
  int to=by>0?255:0;float f=Math.abs(by);int out=0xff;
  for(int shift=16;shift>=0;shift-=8){int v=c>>shift&255;out=out<<8|Math.round(v+(to-v)*f);}
  return out;
 }
 static double luminance(int c){
  double sum=0;double[] weight={.2126,.7152,.0722};
  for(int i=0;i<3;i++){double v=(c>>(16-8*i)&255)/255.0;sum+=weight[i]*(v<=.03928?v/12.92:Math.pow((v+.055)/1.055,2.4));}
  return sum;
 }
 static double contrast(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
 /** Black or white legend, whichever reads better on this cap. */
 static int inkOn(int cap){return contrast(0xff0a0c10,cap)>=contrast(0xffffffff,cap)?0xff0a0c10:0xffffffff;}
 boolean pale(){return luminance(casing)>.2;}
 /** Seams, frames and screw rims on the case. */
 int line(){return pale()?tone(casing,-.3f):tone(casing,.14f);}
 /** Faint engraving on the touchpad. */
 int engraving(){return pale()?tone(casing,-.45f):tone(casing,.28f);}
 private static String css(int c){return String.format("#%06x",c&0xffffff);}
 /** Read by assets/terminal/terminal.js, in this order. */
 String css(){return css(page)+","+css(casing)+","+css(line())+","+css(accent)+","+css(light)+","+css(tone(accent,-.82f))+","+css(mark)+","+css(inkOn(light));}
}
