package app.cyberdeck;
import java.util.Arrays;
public class CompactAbntCheck {
 public static void main(String[] args){
  int[][] letters=CompactAbnt.rows(CompactAbnt.LETTERS,false);
  if(letters.length!=3||letters[1][9]!='ç'||CompactAbnt.rows(CompactAbnt.LETTERS,true)[1][9]!='Ç')throw new AssertionError("Ç no layout principal");
  for(int layer:new int[]{CompactAbnt.LETTERS,CompactAbnt.NUMBERS,CompactAbnt.ACCENTS})
   for(int[] row:CompactAbnt.rows(layer,false))if(row.length>10)throw new AssertionError("mais de 10 posições por fileira");
  for(boolean symbols:new boolean[]{false,true})for(boolean shift:new boolean[]{false,true}){
   int[][] full=CompactAbnt.full(symbols,shift);
   for(int r=0;r<4;r++)if(full[r].length!=(r==3?10:11))throw new AssertionError("fileira de tamanho errado");
  }
  int[][] full=CompactAbnt.full(false,false);
  if(full[0][1]!='1'||full[0][10]!='0'||full[1][10]!=AbntKeyboard.ACUTE||full[2][9]!='ç'||full[2][10]!=AbntKeyboard.TILDE||full[3][0]!='z')throw new AssertionError("ordem ABNT2");
  AbntKeyboard compose=new AbntKeyboard();
  int[] accents=CompactAbnt.rows(CompactAbnt.ACCENTS,false)[0];
  if(Arrays.stream(accents).noneMatch(x->x==AbntKeyboard.TILDE))throw new AssertionError("til ausente");
  compose.press(AbntKeyboard.TILDE);
  if(!Arrays.equals(compose.press('a'),new int[]{'ã'}))throw new AssertionError("composição de ã");
  System.out.println("PASS: ABNT2 compacto, Ç primário e acentos compostos");
 }
}
