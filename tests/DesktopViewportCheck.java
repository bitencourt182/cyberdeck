package app.cyberdeck;
public class DesktopViewportCheck {
 static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError(expected+" != "+actual);}
 public static void main(String[] args){
  eq(360,DesktopViewport.height(360,true,300));eq(500,DesktopViewport.height(800,false,300));eq(120,DesktopViewport.height(360,false,300));eq(0,DesktopViewport.height(0,false,300));
  DesktopViewport.Bounds t=DesktopViewport.fit(360,480,1080,1440);eq(360,Math.round(t.width));eq(480,Math.round(t.height));t=DesktopViewport.fit(360,480,1080,1080);eq(360,Math.round(t.height));eq(60,Math.round(t.top));
  DesktopViewport.Bounds b=DesktopViewport.fit(360,360,1024,1024);eq(360,Math.round(b.width));eq(360,Math.round(b.height));
  b=DesktopViewport.fit(360,360,1920,1080);eq(360,Math.round(b.width));eq(203,Math.round(b.height));eq(79,Math.round(b.top));
  b=DesktopViewport.fit(800,174,1024,768);eq(232,Math.round(b.width));eq(284,Math.round(b.left));
  System.out.println("PASS área da tela: em pé, deitada e imagem sem distorção");
 }
}
