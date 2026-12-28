package app.cyberdeck;
import java.text.Normalizer;

/** Compact Brazilian ABNT2 rows, with local dead-key composition. */
final class AbntKeyboard {
 static final int ACUTE=-0x0301, GRAVE=-0x0300, TILDE=-0x0303, CIRCUMFLEX=-0x0302, DIAERESIS=-0x0308;
 static final int BACK=0xff08,TAB=0xff09,ENTER=0xff0d,ESC=0xff1b,LEFT=0xff51,UP=0xff52,RIGHT=0xff53,DOWN=0xff54,DEL=0xffff;
 static final int CAPS=-1,SHIFT=-2;
 private static final int[][][] ROWS={
  { {'\'','"','¬'}, {'1','!','¹'}, {'2','@','²'}, {'3','#','³'}, {'4','$','£'}, {'5','%','¢'}, {'6',DIAERESIS,'¬'}, {'7','&'}, {'8','*'}, {'9','('}, {'0',')'}, {'-','_'}, {'=','+','§'}, {BACK} },
  { {TAB}, {'q','Q','/'}, {'w','W','?'}, {'e','E','°'}, {'r','R','®'}, {'t','T'}, {'y','Y'}, {'u','U'}, {'i','I'}, {'o','O'}, {'p','P'}, {ACUTE,GRAVE,'´'}, {'[','{','ª'} },
  { {CAPS}, {'a','A'}, {'s','S'}, {'d','D'}, {'f','F'}, {'g','G'}, {'h','H'}, {'j','J'}, {'k','K'}, {'l','L'}, {'ç','Ç',ACUTE}, {TILDE,CIRCUMFLEX,'~'}, {']','}','º'}, {ENTER} },
  { {SHIFT}, {'\\','|'}, {'z','Z'}, {'x','X'}, {'c','C','©'}, {'v','V'}, {'b','B'}, {'n','N'}, {'m','M','µ'}, {',','<'}, {'.','>'}, {';',':'}, {'/','?','°'}, {SHIFT} }
 };
 static int count(int row){return ROWS[row].length;}
 static int at(int row,int col,int layer){int[] k=ROWS[row][col];return layer<k.length?k[layer]:k[0];}
 private int pending;
 void clear(){pending=0;}
 /** Accent waiting for its letter, or 0. */
 int pending(){return pending;}
 static String label(int sym){
  switch(sym){case ACUTE:return "´";case GRAVE:return "`";case TILDE:return "~";case CIRCUMFLEX:return "^";case DIAERESIS:return "¨";
   case BACK:return "⌫";case TAB:return "Tab";case ENTER:return "↵";case SHIFT:return "⇧";case CAPS:return "Caps";default:return new String(Character.toChars(sym));}
 }
 int[] press(int sym){
  if(sym<0){int old=pending;pending=sym;return old==0?new int[0]:new int[]{wire(label(old).codePointAt(0))};}
  if(pending==0)return new int[]{wire(sym)};
  int accent=pending;pending=0;
  if(sym==BACK||sym==ESC)return new int[0];
  int mark=label(accent).codePointAt(0);
  if(sym==' ')return new int[]{wire(mark)};
  if(Character.isLetter(sym)){
   String composed=Normalizer.normalize(new String(Character.toChars(sym))+new String(Character.toChars(-accent)),Normalizer.Form.NFC);
   if(composed.codePointCount(0,composed.length())==1)return new int[]{wire(composed.codePointAt(0))};
  }
  return new int[]{wire(mark),wire(sym)};
 }
 private static int wire(int value){return value<=255||(value>=0xff00&&value<=0xffff)?value:0x01000000|value;}
}
