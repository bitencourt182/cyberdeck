package app.cyberdeck;
public class DesktopViewportCheck {
 static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError(expected+" != "+actual);}
 public static void main(String[] args){
  eq(360,DesktopViewport.width(360,false,1));eq(400,DesktopViewport.width(800,true,1));eq(340,DesktopViewport.width(740,true,1));eq(256,DesktopViewport.width(640,true,1));eq(1350,DesktopViewport.width(2700,true,3));eq(0,DesktopViewport.width(0,true,1));
  DesktopViewport.Bounds t=DesktopViewport.fit(360,480,1080,1440);eq(360,Math.round(t.width));eq(480,Math.round(t.height));t=DesktopViewport.fit(360,480,1080,1080);eq(360,Math.round(t.height));eq(60,Math.round(t.top));
  DesktopViewport.Bounds b=DesktopViewport.fit(360,360,1024,1024);eq(360,Math.round(b.width));eq(360,Math.round(b.height));
  b=DesktopViewport.fit(360,360,1920,1080);eq(360,Math.round(b.width));eq(203,Math.round(b.height));eq(79,Math.round(b.top));
  b=DesktopViewport.fit(800,174,1024,768);eq(232,Math.round(b.width));eq(284,Math.round(b.left));
  System.out.println("PASS área da tela: em pé, ao lado do teclado e imagem sem distorção");
 }
}
