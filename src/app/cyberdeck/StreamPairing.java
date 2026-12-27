package app.cyberdeck;

import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.Locale;
import java.util.concurrent.*;

/** Runs the GameStream handshake and the guest approval side by side; the person never sees a PIN. */
final class StreamPairing {
 private static final int LIMIT_MS=30000,EXIT_MS=12000;
 interface Approver {
  /** Runs the guest helper and returns its exit code. It ends only after the whole handshake. */
  int approve(String pin,String device)throws Exception;
  void cancel();
 }
 private StreamPairing(){}
 static String command(String pin,String device){
  if(!pin.matches("[0-9]{4}"))throw new IllegalArgumentException("PIN inválido.");
  return "$HOME/.local/bin/cyberdeck-pair "+pin+" "+checked(device);
 }
 private static String checked(String device){if(!device.matches("[A-Za-z0-9_-]{1,40}"))throw new IllegalArgumentException("Nome do aparelho inválido.");return device;}
 /** Approval through the exec channel of an already authenticated, host-key-pinned session. */
 static Approver over(Ssh ssh){return new Approver(){
  public int approve(String pin,String device)throws Exception{return ssh.exec(command(pin,device),LIMIT_MS);}
  public void cancel(){ssh.close();}
 };}
 static String deviceName(String model){
  String s=model==null?"":model.replaceAll("[^A-Za-z0-9_-]+","-").replaceAll("^-+|-+$","");
  s=s.isEmpty()?"Cyberdeck":"Cyberdeck-"+s;return s.length()>35?s.substring(0,35):s;
 }
 /** {@code expected} is the certificate of an earlier pairing with this address, or null the first time. Uses up and closes {@code host}. */
 static X509Certificate run(StreamHost host,String base,X509Certificate expected,Approver guest)throws StreamException{
  // Unique per attempt: the server keeps an abandoned attempt listed for minutes and the helper matches by name.
  checked(base);String device=checked(base+String.format(Locale.ROOT,"-%04x",new SecureRandom().nextInt(0x10000)));
  String pin=String.format(Locale.ROOT,"%04d",new SecureRandom().nextInt(10000));
  ExecutorService pool=Executors.newFixedThreadPool(2,r->{Thread t=new Thread(r,"cyberdeck-pair");t.setDaemon(true);return t;});
  CompletionService<Object> order=new ExecutorCompletionService<>(pool);
  long end=System.nanoTime()+LIMIT_MS*1_000_000L;CountDownLatch waiting=new CountDownLatch(1);
  try{
   Future<Object> handshake=order.submit(()->host.pair(pin,device,waiting::countDown));
   while(!waiting.await(50,TimeUnit.MILLISECONDS))if(handshake.isDone())return result(handshake,expected);
   Future<Object> approval=order.submit(()->guest.approve(pin,device));
   Future<Object> first=order.poll(end-System.nanoTime(),TimeUnit.NANOSECONDS);
   if(first==null)throw failed("O pareamento demorou demais.",null);
   if(first==approval){
    int code=exit(approval);
    if(code!=0)throw failed(code==127?"O auxiliar cyberdeck-pair não está instalado na VM.":"A VM recusou o pareamento (código "+code+").",null);
    if(order.poll(Math.max(0,end-System.nanoTime()),TimeUnit.NANOSECONDS)==null)throw failed("O pareamento demorou demais.",null);
   }
   X509Certificate server=result(handshake,expected);
   // The handshake is already proven over pinned TLS; let the helper finish before its SSH session closes.
   try{int code=(Integer)approval.get(EXIT_MS,TimeUnit.MILLISECONDS);if(code!=0)throw failed("A VM informou falha no pareamento (código "+code+").",null);}
   catch(ExecutionException|TimeoutException e){throw failed("O auxiliar da VM não confirmou o pareamento.",e);}
   return server;
  }catch(InterruptedException e){Thread.currentThread().interrupt();throw failed("Pareamento cancelado.",e);
  }finally{guest.cancel();host.close();pool.shutdownNow();}
 }
 private static int exit(Future<Object> f)throws StreamException,InterruptedException{
  try{return (Integer)f.get();}catch(ExecutionException e){throw failed("Falha no SSH durante o pareamento.",e.getCause());}
 }
 private static X509Certificate result(Future<Object> f,X509Certificate expected)throws StreamException,InterruptedException{
  try{
   X509Certificate c=(X509Certificate)f.get();
   if(expected!=null&&!expected.equals(c))throw new StreamException(StreamException.Kind.IDENTITY,"A identidade do servidor de streaming mudou.");
   return c;
  }catch(ExecutionException e){if(e.getCause() instanceof StreamException)throw (StreamException)e.getCause();throw failed("Falha no pareamento.",e.getCause());}
 }
 private static StreamException failed(String m,Throwable cause){return new StreamException(StreamException.Kind.PAIRING,m,cause);}
}
