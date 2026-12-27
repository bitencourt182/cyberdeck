package app.cyberdeck;

/** Failure classes shown to the person: route, capture, decoder, host. */
public class StreamSessionCheck {
 static void eq(Object a,Object b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  eq(StreamException.Kind.ROUTE,StreamSession.stage(2,-1).kind);eq(StreamException.Kind.ROUTE,StreamSession.stage(4,-1).kind);
  eq(StreamException.Kind.ROUTE,StreamSession.stage(8,-1).kind);
  eq(StreamException.Kind.DECODER,StreamSession.stage(9,StreamSession.NO_DECODER).kind);
  eq(StreamException.Kind.HOST,StreamSession.stage(4,503).kind);
  eq(StreamException.Kind.CAPTURE,StreamSession.ending(-100).kind);eq(StreamException.Kind.CAPTURE,StreamSession.ending(-102).kind);eq(StreamException.Kind.CAPTURE,StreamSession.ending(-104).kind);
  eq(StreamException.Kind.ROUTE,StreamSession.ending(-101).kind);eq(StreamException.Kind.ROUTE,StreamSession.ending(110).kind);
  eq(StreamException.Kind.HOST,StreamSession.ending(0).kind);
  if(!StreamSession.stage(4,-1).getMessage().contains("48010")||!StreamSession.ending(-100).getMessage().contains("47998"))throw new AssertionError("portas ausentes na mensagem");
  System.out.println("PASS streaming: falhas de rota, captura, decodificador e servidor são distintas");
 }
}
