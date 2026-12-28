package app.cyberdeck;

/** Size of the remote desktop: pixels along the short edge of the phone. The rest follows its shape, so text keeps its size when it turns. */
final class Resolution {
 static final int MIN=480,DEFAULT=1080,MAX=2160,STEP=8;
 /** Limits of either dimension; tools/guest checks the same ones. */
 static final int LEAST=320,EDGE=3440;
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
 /** Width and height for an area of a window with that short edge. Never more pixels than the largest square. */
 static int[] shape(int side,int areaWidth,int areaHeight,int shortEdge){
  if(areaWidth<=0||areaHeight<=0||shortEdge<=0)return new int[]{side,side};
  double w=(double)side*areaWidth/shortEdge,h=(double)side*areaHeight/shortEdge,scale=Math.min(1,Math.min(MAX/Math.sqrt(w*h),EDGE/Math.max(w,h)));
  return new int[]{even(w*scale),even(h*scale)};
 }
 private static int even(double n){return Math.max(LEAST,(int)(n+1e-6)/STEP*STEP);}
 static String label(int side){for(int i=0;i<PRESETS.length;i++)if(PRESETS[i]==side)return NAMES[i]+" · "+side;return "Personalizada · "+side;}
 /** Bitrate follows the pixel count: 7 Mbps at 1080. */
 static int kbps(int width,int height){return (int)Math.max(4000,Math.min(16000,7000L*width*height/(1080*1080)));}
}
