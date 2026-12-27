package app.cyberdeck;
import java.util.Arrays;
public class AbntCheck {
 public static void main(String[] args){
  if(AbntKeyboard.at(2,10,0)!='ç'||AbntKeyboard.at(2,10,1)!='Ç'||AbntKeyboard.at(1,1,2)!='/')throw new AssertionError("layout ABNT2");
  AbntKeyboard k=new AbntKeyboard();
  if(k.press(AbntKeyboard.ACUTE).length!=0||!Arrays.equals(k.press('a'),new int[]{'á'}))throw new AssertionError("agudo");
  k.press(AbntKeyboard.TILDE);if(!Arrays.equals(k.press('O'),new int[]{'Õ'}))throw new AssertionError("til");
  k.press(AbntKeyboard.CIRCUMFLEX);if(!Arrays.equals(k.press(' '),new int[]{'^'}))throw new AssertionError("acento isolado");
  k.press(AbntKeyboard.GRAVE);k.press(0xff08);if(!Arrays.equals(k.press('a'),new int[]{'a'}))throw new AssertionError("cancelar acento");
  if(!Arrays.equals(k.press('€'),new int[]{0x010020ac}))throw new AssertionError("Unicode RFB");
  System.out.println("PASS ABNT2: Ç, Shift, AltGr, composição e keysyms Unicode");
 }
}
