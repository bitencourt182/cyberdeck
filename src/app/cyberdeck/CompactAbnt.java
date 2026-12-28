package app.cyberdeck;

/** Brazilian keyboard ten columns wide: ABNT2 order, with a layer for what does not fit. */
final class CompactAbnt {
 static final int LETTERS=0,NUMBERS=1;
 private CompactAbnt(){}
 private static int[] chars(String s){return s.codePoints().toArray();}
 private static int[] cut(int row,int from,int count,boolean shift){int[] k=new int[count];for(int i=0;i<count;i++)k[i]=AbntKeyboard.at(row,from+i,shift?1:0);return k;}
 /** Digits plus three rows in ABNT2 order, ten columns wide. The last row leaves room for Shift. */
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
