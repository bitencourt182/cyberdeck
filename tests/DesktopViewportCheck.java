package app.pocket;
public class DesktopViewportCheck {
 static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError(expected+" != "+actual);}
 public static void main(String[] args){
  eq(360,DesktopViewport.height(360,650,200));
  eq(174,DesktopViewport.height(800,360,186));
  eq(0,DesktopViewport.height(360,0,200));
  eq(35,DesktopViewport.height(800,105,186));
  DesktopViewport.Bounds b=DesktopViewport.fit(360,360,1024,1024);eq(360,Math.round(b.width));eq(360,Math.round(b.height));
  b=DesktopViewport.fit(360,360,1920,1080);eq(360,Math.round(b.width));eq(203,Math.round(b.height));eq(79,Math.round(b.top));
  b=DesktopViewport.fit(800,174,1024,768);eq(174,Math.round(b.width));eq(313,Math.round(b.left));
  System.out.println("PASS 1:1 viewport: retrato, altura limitada e imagem sem distorção");
 }
}
