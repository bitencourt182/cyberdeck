package app.cyberdeck;

/** Side of the remote desktop, which is always square. */
final class Resolution {
 static final int MIN=480,DEFAULT=1080,MAX=2160,STEP=8;
 static final int[] PRESETS={720,1080,1440};
 private static final String[] NAMES={"Letras grandes","Padrão","Mais espaço"};
 private Resolution(){}
 static boolean valid(int side){return side>=MIN&&side<=MAX&&side%STEP==0;}
 /** Rounds to the nearest multiple the guest and the encoder accept. */
 static int parse(String typed){
  int n;try{n=Integer.parseInt(typed.trim());}catch(NumberFormatException e){n=0;}
  if(n<MIN||n>MAX)throw new IllegalArgumentException("Use um número entre "+MIN+" e "+MAX+".");
  return (n+STEP/2)/STEP*STEP;
 }
 static String size(int side){return side+" × "+side;}
 static String label(int side){for(int i=0;i<PRESETS.length;i++)if(PRESETS[i]==side)return NAMES[i]+" · "+size(side);return "Personalizada · "+size(side);}
 /** Bitrate follows the pixel count: 7 Mbps at 1080. */
 static int kbps(int width,int height){return (int)Math.max(4000,Math.min(16000,7000L*width*height/(1080*1080)));}
}
