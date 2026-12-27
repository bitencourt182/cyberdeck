package app.cyberdeck;
import java.util.*;
public class SkinCheck {
 static void reads(Skin s,String what,int ink,int back,double least){double c=Skin.contrast(ink,back);if(c<least)throw new AssertionError(s.id+" "+what+": "+c);}
 public static void main(String[] args){
  Set<String> ids=new HashSet<>();
  for(Skin s:Skin.ALL){
   if(!ids.add(s.id)||!s.id.matches("[a-z]+")||Skin.find(s.id)!=s)throw new AssertionError(s.id);
   // caps are gradients: check the ends, not the middle
   for(float t:new float[]{.05f,-.2f}){
    reads(s,"tecla",s.keyInk,Skin.tone(s.key,t),4.5);reads(s,"modificadora",s.modInk,Skin.tone(s.mod,t),4.5);
    for(int cap:new int[]{s.hot,s.accent,s.light})reads(s,"destaque",Skin.inkOn(cap),Skin.tone(cap,t),3);
   }
   reads(s,"botão",s.light,Skin.tone(s.accent,-.82f),4.5);reads(s,"página",s.light,s.page,4.5);reads(s,"marca",s.mark,s.page,4.5);reads(s,"dobradiça",s.mark,0xff000000,4.5);
   reads(s,"texto",0xffa0a0a8,s.page,4.5);reads(s,"erro",0xffff6b6b,s.page,4.5);
   if(!s.css().matches("(#[0-9a-f]{6},){7}#[0-9a-f]{6}"))throw new AssertionError(s.css());
  }
  if(Skin.find("sumiu")!=Skin.ALL[0]||Skin.find(null)!=Skin.ALL[0]||Skin.tone(0xff102030,0)!=0xff102030||Skin.tone(0xff102030,1)!=0xffffffff)throw new AssertionError("padrão");
  System.out.println("PASS temas: "+Skin.ALL.length+" paletas com contraste legível");
 }
}
