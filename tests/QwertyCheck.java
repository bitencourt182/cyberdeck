package app.cyberdeck;
public class QwertyCheck {
 public static void main(String[] args){
  String[] rows=QwertyLayout.letters(false);
  if(rows.length!=3||!rows[0].equals("qwertyuiop")||!rows[1].equals("asdfghjkl")||!rows[2].equals("zxcvbnm"))throw new AssertionError();
  if(!QwertyLayout.letters(true)[0].equals("QWERTYUIOP"))throw new AssertionError();
  if(!QwertyLayout.symbols()[0].equals("1234567890"))throw new AssertionError();
  System.out.println("PASS: três fileiras QWERTY e números separados");
 }
}
