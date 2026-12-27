package app.cyberdeck;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
public class SecretCheck {
 public static void main(String[] a)throws Exception{
  SecretKeySpec k=new SecretKeySpec(new byte[32],"AES");
  Favorites f=new Favorites("Casa","192.168.1.1","22","me","SHA256:"+"A".repeat(43));
  Favorites other=new Favorites("Casa","192.168.1.2","22","me",f.pin);
  String pw="senha teste 🔐"; String en=SecretBox.seal(k,f,pw);
  if(en.contains(pw)||en.equals(SecretBox.seal(k,f,pw))||!SecretBox.open(k,f,en).equals(pw))throw new AssertionError();
  reject(()->SecretBox.open(k,other,en));
  int last=en.length()/2; reject(()->SecretBox.open(k,f,en.substring(0,last)+(en.charAt(last)=='a'?'b':'a')+en.substring(last+1)));
  System.out.println("PASS AES-GCM: round trip, nonce único, isolamento por host e rejeição de alteração");
 }
 interface Attempt{void run()throws Exception;}
 static void reject(Attempt body)throws Exception{try{body.run();}catch(GeneralSecurityException expected){return;}throw new AssertionError("Dado inválido aceito");}
}
