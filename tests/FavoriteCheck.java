package app.cyberdeck;
import java.util.*;
public class FavoriteCheck {
 static String pack(String... parts){return String.join(".",Arrays.stream(parts).map(p->Base64.getUrlEncoder().withoutPadding().encodeToString(p.getBytes(java.nio.charset.StandardCharsets.UTF_8))).toArray(String[]::new));}
 public static void main(String[] args){
  String pin="SHA256:"+"A".repeat(43); Favorites f=new Favorites("Viagem · casa","vm","22","usuário",pin);
  for(String old:new String[]{pack(f.name,f.host,f.port,f.user,pin,"5901"),pack(f.name,f.host,f.port,f.user,pin,"5901","3389","outro","old"),f.encode()})if(!Favorites.decode(old).encode().equals(f.encode()))throw new AssertionError("migration");
  if(!Favorites.decode(new Favorites("Novo","vm","22","user","").encode()).pin.isEmpty())throw new AssertionError("empty pin");
  try{Favorites.decode("damaged");throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("PASS: favoritos antigos preservam host, porta, usuário e pin SSH");
 }
}
