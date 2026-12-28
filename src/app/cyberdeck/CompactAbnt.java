package app.cyberdeck;

/** Brazilian alpha block for narrow keys: ABNT2 order in portrait, layers for what does not fit. */
final class CompactAbnt {
 static final int LETTERS=0,NUMBERS=1,ACCENTS=2;
 private CompactAbnt(){}
 private static int[] chars(String s){return s.codePoints().toArray();}
 static int[][] rows(int layer,boolean shift){
  if(layer==LETTERS)return shift?new int[][]{chars("QWERTYUIOP"),chars("ASDFGHJKLÇ"),chars("ZXCVBNM")}:
      new int[][]{chars("qwertyuiop"),chars("asdfghjklç"),chars("zxcvbnm")};
  if(layer==NUMBERS)return shift?new int[][]{chars("!@#$%¨&*()"),chars("_+{}<>|¬¢£"),chars("§°ªº\"'`")}:
      new int[][]{chars("1234567890"),chars("-=[]/\\;,.?"),chars("!@#$%&*")};
  return new int[][]{
   {AbntKeyboard.ACUTE,AbntKeyboard.GRAVE,AbntKeyboard.TILDE,AbntKeyboard.CIRCUMFLEX,AbntKeyboard.DIAERESIS,'ç','Ç','á','é','ã'},
   {AbntKeyboard.ESC,AbntKeyboard.TAB,AbntKeyboard.LEFT,AbntKeyboard.UP,AbntKeyboard.DOWN,AbntKeyboard.RIGHT,AbntKeyboard.DEL,':','_', '+'},
   chars("àóíúêôõ")
  };
 }
 private static int[] cut(int row,int from,int count,boolean shift){int[] k=new int[count];for(int i=0;i<count;i++)k[i]=AbntKeyboard.at(row,from+i,shift?1:0);return k;}
 /** Portrait: digits plus three rows in ABNT2 order, ten columns wide. The last row leaves room for Shift. */
 static int[][] full(boolean symbols,boolean shift){
  int[] digits=cut(0,1,10,shift);
  if(symbols)return new int[][]{digits,chars("=+[]{}\\|<>"),chars("'\";:?&*()_"),chars(shift?"ªº°§£¢¬`^":"!@#$%ªº`^")};
  return new int[][]{digits,cut(1,1,10,shift),cut(2,1,10,shift),cut(3,2,9,shift)};
 }
 static String label(int k){switch(k){
  case AbntKeyboard.ESC:return "Esc";case AbntKeyboard.DEL:return "Del";
  case AbntKeyboard.LEFT:return "←";case AbntKeyboard.UP:return "↑";case AbntKeyboard.DOWN:return "↓";case AbntKeyboard.RIGHT:return "→";
  default:return AbntKeyboard.label(k);
 }}
}
