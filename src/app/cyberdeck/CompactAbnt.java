package app.cyberdeck;

/** Brazilian 40%-style alpha block; numbers, accents and navigation live in layers. */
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
 static String label(int k){switch(k){
  case AbntKeyboard.ESC:return "Esc";case AbntKeyboard.DEL:return "Del";
  case AbntKeyboard.LEFT:return "←";case AbntKeyboard.UP:return "↑";case AbntKeyboard.DOWN:return "↓";case AbntKeyboard.RIGHT:return "→";
  default:return AbntKeyboard.label(k);
 }}
}
