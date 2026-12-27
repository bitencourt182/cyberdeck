package app.cyberdeck;

import java.util.Base64;
import java.nio.charset.StandardCharsets;

final class Favorites {
 final String name,host,port,user,pin;
 Favorites(String n,String h,String p,String u,String k){
  name=n.trim();host=h.trim();port=p;user=u.trim();pin=k;
  if(name.isEmpty()||name.length()>64||name.matches("(?s).*\\p{Cntrl}.*"))throw new IllegalArgumentException("Use um nome de 1 a 64 caracteres.");
  if(host.isEmpty()||user.isEmpty()||(!pin.isEmpty()&&!pin.matches("SHA256:[A-Za-z0-9+/]{43}")))throw new IllegalArgumentException("Confira host, usuário e identidade SSH da conexão.");
  int i=Integer.parseInt(port);if(i<1||i>65535)throw new IllegalArgumentException("Porta inválida.");
 }
 Favorites withSshPin(String pin){return new Favorites(name,host,port,user,pin);}
 String encode(){
  String[] fields={name,host,port,user,pin};
  StringBuilder out=new StringBuilder();
  for(String s:fields){if(out.length()>0)out.append('.');out.append(Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8)));}
  return out.toString();
 }
 static Favorites decode(String value){
  String[] a=value.split("\\.",-1);
  if(a.length!=5&&a.length!=6&&a.length!=9)throw new IllegalArgumentException("Favorito inválido.");
  for(int i=0;i<5;i++)a[i]=new String(Base64.getUrlDecoder().decode(a[i]),StandardCharsets.UTF_8);
  return new Favorites(a[0],a[1],a[2],a[3],a[4]);
 }
}
