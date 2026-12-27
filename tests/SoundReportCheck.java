package app.cyberdeck;
public class SoundReportCheck {
 static void eq(String want,String got){if(!want.equals(got))throw new AssertionError(want+" != "+got);}
 public static void main(String[] args){
  eq("não iniciou no celular.",SoundReport.describe(false,null,0,0,0,0,50));
  eq("a VM não enviou nada.",SoundReport.describe(true,null,48000,0,0,0,50));
  eq("o celular recusou a saída (x).",SoundReport.describe(true,"x",48000,0,0,0,50));
  eq("chegou só silêncio da VM (10 s).",SoundReport.describe(true,null,48000,480000,3,470000,50));
  eq("chegou (10 s), mas o celular não tocou.",SoundReport.describe(true,null,48000,480000,9000,0,50));
  eq("tocou, mas o volume de mídia está no zero.",SoundReport.describe(true,null,48000,480000,9000,470000,0));
  eq("tocou 9 de 10 s, nível 50%, volume 40%.",SoundReport.describe(true,null,48000,480000,16384,470000,40));
  System.out.println("PASS som: o relatório aponta onde o áudio parou");
 }
}
