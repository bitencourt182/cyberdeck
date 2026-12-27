package app.cyberdeck;

/** Says in one line how far the VM's sound got. */
final class SoundReport {
 private SoundReport(){}
 static String describe(boolean opened,String problem,int rate,long received,int peak,long played,int volume){
  if(!opened)return "não iniciou no celular.";
  long s=received/rate;
  if(received==0)return problem==null?"a VM não enviou nada.":"o celular recusou a saída ("+problem+").";
  if(peak<33)return "chegou só silêncio da VM ("+s+" s).";
  if(problem!=null)return "o celular recusou a saída ("+problem+").";
  if(played==0)return "chegou ("+s+" s), mas o celular não tocou.";
  if(volume==0)return "tocou, mas o volume de mídia está no zero.";
  return "tocou "+played/rate+" de "+s+" s, nível "+peak*100L/32768+"%, volume "+volume+"%.";
 }
}
