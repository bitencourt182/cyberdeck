package app.cyberdeck;
public class ResolutionCheck {
 static void check(boolean ok,String m){if(!ok)throw new AssertionError(m);}
 public static void main(String[] args){
  for(int p:Resolution.PRESETS)check(Resolution.valid(p)&&Resolution.parse(""+p)==p,"predefinida "+p);
  check(Resolution.valid(Resolution.DEFAULT)&&Resolution.DEFAULT==1080,"padrão");
  check(Resolution.parse(" 900 ")==904&&Resolution.parse("480")==480&&Resolution.parse("2160")==2160,"arredondamento");
  for(int n=Resolution.MIN;n<=Resolution.MAX;n++)check(Resolution.valid(Resolution.parse(""+n)),"inválida "+n);
  for(String bad:new String[]{"","abc","479","2161","-1080","1920x1080","99999999999"})try{Resolution.parse(bad);throw new AssertionError(bad);}catch(IllegalArgumentException expected){}
  check(!Resolution.valid(0)&&!Resolution.valid(1081)&&!Resolution.valid(4096),"valid");
  check(Resolution.label(1080).equals("Padrão · 1080 × 1080")&&Resolution.label(904).equals("Personalizada · 904 × 904"),"rótulos");
  check(Resolution.kbps(1080,1080)==7000&&Resolution.kbps(480,480)==4000&&Resolution.kbps(1440,1440)==12444&&Resolution.kbps(2160,2160)==16000,"taxa");
  System.out.println("PASS resolução: sempre quadrada, limites, arredondamento e taxa de vídeo");
 }
}
