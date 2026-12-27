package app.cyberdeck;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.*;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.*;

/** Loopback server side of GameStream pairing, following Sunshine 2026.914 nvhttp.cpp (phases, blocking PIN, 409, 401). */
final class FakeGameStream implements Closeable {
 static final class Pairing {String device,salt;X509Certificate client;byte[] key,secret,challenge,clientHash;final CompletableFuture<String> pin=new CompletableFuture<>();final CompletableFuture<Boolean> done=new CompletableFuture<>();}
 final StreamIdentity identity;PrivateKey signer;boolean lieAboutHash;
 final ServerSocket http,https;
 final Map<String,Pairing> pending=new ConcurrentHashMap<>();
 final Set<String> authorized=ConcurrentHashMap.newKeySet();
 final List<String> requests=Collections.synchronizedList(new ArrayList<>());
 volatile int running;volatile String launchError,resumeError;volatile String apps="<App><IsHdrSupported>0</IsHdrSupported><AppTitle>Low Res Desktop</AppTitle><ID>7</ID></App><App><AppTitle>Desktop</AppTitle><ID>881448767</ID></App>";
 private final ExecutorService pool=Executors.newCachedThreadPool(r->{Thread t=new Thread(r);t.setDaemon(true);return t;});
 FakeGameStream(StreamIdentity id)throws Exception{this(id,0);}
 FakeGameStream(StreamIdentity id,int tlsPort)throws Exception{
  identity=id;signer=id.key;http=new ServerSocket(0,20,InetAddress.getLoopbackAddress());
  KeyStore ks=KeyStore.getInstance("PKCS12");ks.load(null);ks.setKeyEntry("s",id.key,new char[0],new java.security.cert.Certificate[]{id.certificate});
  KeyManagerFactory kmf=KeyManagerFactory.getInstance("SunX509");kmf.init(ks,new char[0]);
  SSLContext c=SSLContext.getInstance("TLS");c.init(kmf.getKeyManagers(),new TrustManager[]{new X509ExtendedTrustManager(){
   public void checkClientTrusted(X509Certificate[] a,String b){}public void checkClientTrusted(X509Certificate[] a,String b,Socket s){}public void checkClientTrusted(X509Certificate[] a,String b,SSLEngine s){}
   public void checkServerTrusted(X509Certificate[] a,String b){}public void checkServerTrusted(X509Certificate[] a,String b,Socket s){}public void checkServerTrusted(X509Certificate[] a,String b,SSLEngine s){}
   public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}}},null);
  https=c.getServerSocketFactory().createServerSocket(tlsPort,20,InetAddress.getLoopbackAddress());((SSLServerSocket)https).setWantClientAuth(true);
  pool.execute(()->accept(http,false));pool.execute(()->accept(https,true));
 }
 private void accept(ServerSocket s,boolean tls){while(!s.isClosed())try{Socket c=s.accept();pool.execute(()->serve(c,tls));}catch(IOException|RejectedExecutionException e){return;}}
 private void serve(Socket socket,boolean tls){
  try(Socket s=socket){
   X509Certificate client=null;if(tls){SSLSession session=((SSLSocket)s).getSession();if(!session.isValid())return;try{client=(X509Certificate)session.getPeerCertificates()[0];}catch(SSLPeerUnverifiedException e){}}
   BufferedReader in=new BufferedReader(new InputStreamReader(s.getInputStream(),StandardCharsets.ISO_8859_1));String line=in.readLine();if(line==null)return;while(!in.readLine().isEmpty()){}
   requests.add((tls?"https ":"http ")+line);
   URI uri=URI.create(line.split(" ")[1]);Map<String,String> q=new HashMap<>();for(String p:uri.getRawQuery().split("&")){String[] a=p.split("=",2);q.put(a[0],a.length>1?a[1]:"");}
   String body=tls&&(client==null||!authorized.contains(hex(client.getEncoded())))?"<root status_code=\"401\" status_message=\"The client is not authorized. Certificate verification failed.\"/>":answer(uri.getPath(),q,tls);
   byte[] b=("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"+body).getBytes(StandardCharsets.UTF_8);
   s.getOutputStream().write(("HTTP/1.1 200 OK\r\nContent-Length: "+b.length+"\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));s.getOutputStream().write(b);s.getOutputStream().flush();
  }catch(Exception e){/* broken client */}
 }
 private static String ok(String x){return "<root status_code=\"200\">"+x+"</root>";}
 private static String fail(int code,String m){return "<root status_code=\""+code+"\" status_message=\""+m+"\"><paired>0</paired><resume>0</resume><gamesession>0</gamesession></root>";}
 private String answer(String path,Map<String,String> q,boolean tls)throws Exception{
  switch(path){
   case "/serverinfo":return ok("<hostname>fixture</hostname><appversion>7.1.431.-1</appversion><GfeVersion>3.23.0.74</GfeVersion><HttpsPort>"+https.getLocalPort()+"</HttpsPort><ServerCodecModeSupport>1</ServerCodecModeSupport><PairStatus>"+(tls?1:0)+"</PairStatus><currentgame>"+running+"</currentgame><state>"+(running>0?"SUNSHINE_SERVER_BUSY":"SUNSHINE_SERVER_FREE")+"</state>");
   case "/pair":return pair(q);
  }
  if(!tls)return fail(404,"Not found");
  switch(path){
   case "/applist":return ok(apps);
   case "/launch":if(running>0)return fail(400,"An app is already running on this host");if(launchError!=null)return launchError;running=Integer.parseInt(q.get("appid"));return ok("<sessionUrl0>rtspenc://127.0.0.1:48010</sessionUrl0><gamesession>1</gamesession>");
   case "/resume":if(resumeError!=null){String e=resumeError;running=0;return e;}if(running==0)return fail(503,"No running app to resume");return ok("<sessionUrl0>rtspenc://127.0.0.1:48010</sessionUrl0><resume>1</resume>");
   case "/cancel":running=0;return ok("<cancel>1</cancel>");
   default:return fail(404,"Not found");
  }
 }
 private String pair(Map<String,String> q)throws Exception{
  if("pairchallenge".equals(q.get("phrase")))return ok("<paired>1</paired>");
  String id=q.get("uniqueid");
  if("getservercert".equals(q.get("phrase"))){
   Pairing p=new Pairing();p.device=q.get("devicename");p.salt=q.get("salt");p.client=(X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(bytes(q.get("clientcert"))));
   if(pending.putIfAbsent(id,p)!=null)return fail(409,"A pairing session with this uniqueid already exists");
   String pin=p.pin.get();p.key=Arrays.copyOf(sha(bytes(p.salt),pin.getBytes(StandardCharsets.US_ASCII)),16);
   return ok("<paired>1</paired><plaincert>"+hex(identity.pem())+"</plaincert>");
  }
  Pairing p=pending.get(id);if(p==null)return fail(400,"Invalid uniqueid");
  if(q.containsKey("clientchallenge")){
   byte[] c=aes(false,p.key,bytes(q.get("clientchallenge")));p.secret=random();p.challenge=random();
   byte[] hash=sha(c,identity.certificate.getSignature(),p.secret);if(lieAboutHash)hash[0]^=1;
   return ok("<paired>1</paired><challengeresponse>"+hex(aes(true,p.key,join(hash,p.challenge)))+"</challengeresponse>");
  }
  if(q.containsKey("serverchallengeresp")){
   p.clientHash=aes(false,p.key,bytes(q.get("serverchallengeresp")));Signature s=Signature.getInstance("SHA256withRSA");s.initSign(signer);s.update(p.secret);
   return ok("<pairingsecret>"+hex(join(p.secret,s.sign()))+"</pairingsecret><paired>1</paired>");
  }
  byte[] all=bytes(q.get("clientpairingsecret")),secret=Arrays.copyOf(all,16),sig=Arrays.copyOfRange(all,16,all.length);
  Signature v=Signature.getInstance("SHA256withRSA");v.initVerify(p.client.getPublicKey());v.update(secret);
  boolean good=v.verify(sig)&&Arrays.equals(p.clientHash,sha(p.challenge,p.client.getSignature(),secret));
  if(good)authorized.add(hex(p.client.getEncoded()));pending.remove(id);p.done.complete(good);
  return ok("<paired>"+(good?1:0)+"</paired>");
 }
 /** Guest helper: waits for the pending device, submits the PIN and blocks until the handshake is over. */
 int guest(String pin,String device)throws Exception{
  for(int i=0;i<200;i++){for(Pairing p:pending.values())if(p.device.equals(device)&&!p.pin.isDone()){p.pin.complete(pin);try{return p.done.get(4,TimeUnit.SECONDS)?0:1;}catch(TimeoutException e){return 1;}}Thread.sleep(20);}
  return 1;
 }
 static byte[] aes(boolean enc,byte[] key,byte[] in)throws Exception{Cipher c=Cipher.getInstance("AES/ECB/NoPadding");c.init(enc?1:2,new SecretKeySpec(key,"AES"));return c.doFinal(in);}
 static byte[] random(){byte[] b=new byte[16];new SecureRandom().nextBytes(b);return b;}
 static byte[] sha(byte[]... p)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-256");for(byte[] x:p)d.update(x);return d.digest();}
 static byte[] join(byte[] a,byte[] b){byte[] c=Arrays.copyOf(a,a.length+b.length);System.arraycopy(b,0,c,a.length,b.length);return c;}
 static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format("%02X",x));return s.toString();}
 static byte[] bytes(String s){byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(2*i,2*i+2),16);return b;}
 public void close()throws IOException{http.close();https.close();pool.shutdownNow();}
}
