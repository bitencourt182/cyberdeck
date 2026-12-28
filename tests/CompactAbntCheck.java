package app.cyberdeck;
import java.util.Arrays;
public class CompactAbntCheck {
 public static void main(String[] args){
  for(boolean symbols:new boolean[]{false,true})for(boolean shift:new boolean[]{false,true}){
   int[][] full=CompactAbnt.full(symbols,shift);
   for(int r=0;r<4;r++)if(full[r].length!=(r==3?9:10))throw new AssertionError("fileira de tamanho errado");
  }
  int[][] full=CompactAbnt.full(false,false);
  if(full[0][0]!='1'||full[0][9]!='0'||full[1][9]!='p'||full[2][9]!='ç'||full[3][0]!='z'||full[3][8]!='.')throw new AssertionError("ordem ABNT2");
  if(CompactAbnt.full(false,true)[2][9]!='Ç')throw new AssertionError("Ç no layout principal");
  AbntKeyboard compose=new AbntKeyboard();
  compose.press(AbntKeyboard.TILDE);
  if(!Arrays.equals(compose.press('a'),new int[]{'ã'}))throw new AssertionError("composição de ã");
  System.out.println("PASS: ABNT2 compacto, Ç primário e acentos compostos");
 }
}
