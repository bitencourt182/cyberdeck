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
  check(Resolution.label(1080).equals("Padrão · 1080")&&Resolution.label(904).equals("Personalizada · 904"),"rótulos");
  check(Resolution.kbps(1080,1080)==7000&&Resolution.kbps(480,480)==4000&&Resolution.kbps(1440,1440)==12444&&Resolution.kbps(2160,2160)==16000,"taxa");
  check(java.util.Arrays.equals(Resolution.shape(1080,1080,2400,1080),new int[]{1080,2400})&&java.util.Arrays.equals(Resolution.shape(1080,1200,1080,1080),new int[]{1200,1080})&&java.util.Arrays.equals(Resolution.shape(720,0,0,0),new int[]{720,720}),"formato do celular");
  for(int n=Resolution.MIN;n<=Resolution.MAX;n+=Resolution.STEP)for(int[] a:new int[][]{{1080,1920},{1080,2310},{1080,2640},{1200,1080},{2400,1080},{1080,1494},{1440,3200},{1800,2200}}){
   int[] s=Resolution.shape(n,a[0],a[1],Math.min(1080,a[0]));check(s[0]%8==0&&s[1]%8==0&&Math.min(s[0],s[1])>=320&&Math.max(s[0],s[1])<=3440&&(long)s[0]*s[1]<=2160*2160&&Math.abs((double)s[0]/s[1]*a[1]/a[0]-1)<.03,"formato "+n+" "+s[0]+"x"+s[1]);}
  System.out.println("PASS resolução: formato do celular, limites, arredondamento e taxa de vídeo");
 }
}
