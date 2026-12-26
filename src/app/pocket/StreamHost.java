package app.pocket;

import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/**
 * GameStream HTTP(S) control client. Plain HTTP carries only the pairing exchange, which authenticates
 * both sides by PIN; everything else uses TLS that accepts exactly one certificate, the one pinned.
 * Raw sockets keep the app-wide cleartext ban for WebView and HttpURLConnection in force.
 */
final class StreamHost {
 static final int HTTP=47989,HTTPS=47984;
 private static final int CONNECT_MS=6000,READ_MS=10000,LAUNCH_MS=30000,PIN_MS=30000,MAX_BODY=1<<20;
 private static final String APP="Desktop";
 private static final class Status extends Exception {final int code;Status(int code,String m){super(m==null?"":m);this.code=code;}}
 static final class Info {boolean paired;int running,codecs;String appVersion,gfeVersion;}
 static final class Launch {
  final String host,sessionUrl,appVersion,gfeVersion;final int codecs,width,height,fps;final byte[] key,iv;
  Launch(String host,Info i,String url,byte[] key,byte[] iv,int w,int h,int fps){this.host=host;sessionUrl=url;appVersion=i.appVersion;gfeVersion=i.gfeVersion;codecs=i.codecs;this.key=key;this.iv=iv;width=w;height=h;this.fps=fps;}
 }
 private final String host;private final int http,https;private final StreamIdentity identity;
 private volatile X509Certificate pin;
 private volatile boolean closed;
 private final Set<Socket> live=Collections.newSetFromMap(new ConcurrentHashMap<>());

 StreamHost(String host,int http,int https,StreamIdentity identity,X509Certificate pin){this.host=host;this.http=http;this.https=https;this.identity=identity;this.pin=pin;}
 /** Aborts whatever is in flight. Closing sockets may touch the network: call off the main thread. */
 void close(){closed=true;for(Socket s:live)try{s.close();}catch(IOException ignored){}}

 // --- session ---------------------------------------------------------------------------------
 Info info()throws StreamException{
  try{return info(call(true,"/serverinfo","",READ_MS,null));}
  catch(Status e){throw refused(e);}
 }
 private static Info info(Element root)throws StreamException{
  Info i=new Info();i.appVersion=need(root,"appversion");i.gfeVersion=text(root,"GfeVersion");i.paired="1".equals(text(root,"PairStatus"));
  i.running=need(root,"state").endsWith("_SERVER_BUSY")?number(root,"currentgame"):0;
  String codecs=text(root,"ServerCodecModeSupport");i.codecs=codecs==null?0:number(root,"ServerCodecModeSupport");return i;
 }
 /** Opens the Desktop app, resuming it when it is already running and ending any other app first. */
 Launch open(int width,int height,int fps,String coreQuery)throws StreamException{
  Info i=info();
  if(!i.paired)throw new StreamException(StreamException.Kind.PAIRING,"O servidor não reconhece este celular.",null,true);
  if((i.codecs&1)==0)throw new StreamException(StreamException.Kind.CAPTURE,"O servidor não oferece vídeo H.264.");
  try{
   int app=0;NodeList apps=call(true,"/applist","",READ_MS,null).getElementsByTagName("App");
   for(int n=0;n<apps.getLength();n++){Element a=(Element)apps.item(n);if(APP.equalsIgnoreCase(text(a,"AppTitle")))app=number(a,"ID");}
   if(app==0)throw new StreamException(StreamException.Kind.HOST,"O aplicativo “Desktop” não existe no Sunshine.");
   byte[] key=new byte[16],iv=new byte[16];SecureRandom random=new SecureRandom();random.nextBytes(key);int id=random.nextInt();ByteBuffer.wrap(iv).putInt(id);
   String query="appid="+app+"&mode="+width+"x"+height+"x"+fps+"&additionalStates=1&sops=0&rikey="+hex(key)+"&rikeyid="+id
    +"&localAudioPlayMode=1&surroundAudioInfo=196610&remoteControllersBitmap=0&gcmap=0&gcpersist=0"+coreQuery;
   if(i.running==app)try{return launch("resume",query,i,key,iv,width,height,fps);}catch(Status e){if(capture(e))throw refused(e);}
   if(i.running!=0)call(true,"/cancel","",LAUNCH_MS,null);
   return launch("launch",query,i,key,iv,width,height,fps);
  }catch(Status e){throw refused(e);}
 }
 /** Ends the running app on the host. */
 void quit()throws StreamException{try{call(true,"/cancel","",LAUNCH_MS,null);}catch(Status e){throw refused(e);}}
 private Launch launch(String verb,String query,Info i,byte[] key,byte[] iv,int w,int h,int fps)throws StreamException,Status{
  Element r=call(true,"/"+verb,query,LAUNCH_MS,null);String ok=text(r,verb.equals("launch")?"gamesession":"resume");
  if(ok==null||ok.equals("0"))throw new Status(500,"");
  return new Launch(host,i,text(r,"sessionUrl0"),key,iv,w,h,fps);
 }
 private static boolean capture(Status e){return e.code==503&&e.getMessage().contains("capture");}
 private static StreamException refused(Status e){
  if(e.code==401)return new StreamException(StreamException.Kind.PAIRING,"O servidor não reconhece este celular.",e,true);
  if(capture(e))return new StreamException(StreamException.Kind.CAPTURE,"O Sunshine não conseguiu capturar ou codificar a tela da VM.",e);
  return new StreamException(StreamException.Kind.HOST,"O Sunshine recusou a sessão (código "+e.code+").",e);
 }

 // --- pairing ---------------------------------------------------------------------------------
 /** Blocks until the PIN is accepted on the host. On success the server certificate is pinned here and returned. */
 X509Certificate pair(String code,String device,Runnable waiting)throws StreamException{
  if(!code.matches("[0-9]{4}"))throw new IllegalArgumentException("PIN");
  X509Certificate before=pin;
  // A stale attempt keeps its id reserved on the server for minutes, so every attempt uses a new one.
  String base="uniqueid="+hex(random(8))+"&devicename="+device+"&updateState=1&";
  boolean done=false;
  try{
   Element info=call(false,"/serverinfo","",READ_MS,null);
   if(Integer.parseInt(need(info,"appversion").split("\\.")[0])<7)throw failed("Versão do servidor sem suporte.",null);
   byte[] salt=random(16),key=Arrays.copyOf(sha(salt,code.getBytes(StandardCharsets.US_ASCII)),16);
   Element r=call(false,"/pair",base+"phrase=getservercert&salt="+hex(salt)+"&clientcert="+hex(identity.pem()),PIN_MS,waiting);
   paired(r);X509Certificate server=StreamIdentity.parse(bytes(need(r,"plaincert")));
   byte[] challenge=random(16);
   r=call(false,"/pair",base+"clientchallenge="+hex(aes(Cipher.ENCRYPT_MODE,key,challenge)),READ_MS,null);paired(r);
   byte[] answer=aes(Cipher.DECRYPT_MODE,key,bytes(need(r,"challengeresponse")));if(answer.length!=48)throw failed("Resposta de pareamento inválida.",null);
   byte[] serverHash=Arrays.copyOf(answer,32),serverChallenge=Arrays.copyOfRange(answer,32,48),secret=random(16);
   r=call(false,"/pair",base+"serverchallengeresp="+hex(aes(Cipher.ENCRYPT_MODE,key,sha(serverChallenge,identity.certificate.getSignature(),secret))),READ_MS,null);paired(r);
   byte[] proof=bytes(need(r,"pairingsecret"));if(proof.length<=16)throw failed("Resposta de pareamento inválida.",null);
   byte[] serverSecret=Arrays.copyOf(proof,16),signature=Arrays.copyOfRange(proof,16,proof.length);
   if(!StreamIdentity.verify(server,serverSecret,signature))throw failed("O servidor não provou possuir o próprio certificado.",null);
   if(!MessageDigest.isEqual(serverHash,sha(challenge,server.getSignature(),serverSecret)))throw failed("O PIN não confere.",null);
   byte[] mine=StreamIdentity.sign(identity.key,secret),all=Arrays.copyOf(secret,16+mine.length);System.arraycopy(mine,0,all,16,mine.length);
   paired(call(false,"/pair",base+"clientpairingsecret="+hex(all),READ_MS,null));
   pin=server;paired(call(true,"/pair",base+"phrase=pairchallenge",READ_MS,null));
   if(!info().paired)throw failed("O servidor não confirmou o pareamento.",null);
   done=true;return server;
  }catch(Status e){throw failed(e.code==409?"Já existe um pareamento em andamento. Tente de novo.":"O servidor recusou o pareamento (código "+e.code+").",e);
  }catch(GeneralSecurityException|IllegalArgumentException e){throw failed("Resposta de pareamento inválida.",e);
  }finally{if(!done)pin=before;}
 }
 private static StreamException failed(String m,Throwable cause){return new StreamException(StreamException.Kind.PAIRING,m,cause);}
 private static void paired(Element r)throws StreamException{if(!"1".equals(text(r,"paired")))throw failed("O servidor recusou o pareamento.",null);}
 private static byte[] random(int n){byte[] b=new byte[n];new SecureRandom().nextBytes(b);return b;}
 private static byte[] sha(byte[]... parts)throws GeneralSecurityException{MessageDigest d=MessageDigest.getInstance("SHA-256");for(byte[] p:parts)d.update(p);return d.digest();}
 // ECB over single-use random blocks is what the protocol defines.
 private static byte[] aes(int mode,byte[] key,byte[] data)throws GeneralSecurityException{Cipher c=Cipher.getInstance("AES/ECB/NoPadding");c.init(mode,new SecretKeySpec(key,"AES"));return c.doFinal(data);}
 private static String hex(byte[] b){StringBuilder s=new StringBuilder(b.length*2);for(byte x:b)s.append(Character.forDigit(x>>4&15,16)).append(Character.forDigit(x&15,16));return s.toString().toUpperCase(Locale.ROOT);}
 private static byte[] bytes(String s){
  if(s.length()%2!=0)throw new IllegalArgumentException("hex");byte[] b=new byte[s.length()/2];
  for(int i=0;i<b.length;i++){int hi=Character.digit(s.charAt(2*i),16),lo=Character.digit(s.charAt(2*i+1),16);if(hi<0||lo<0)throw new IllegalArgumentException("hex");b[i]=(byte)(hi<<4|lo);}
  return b;
 }

 // --- transport -------------------------------------------------------------------------------
 private Element call(boolean tls,String path,String query,int readMs,Runnable sent)throws StreamException,Status{
  X509Certificate expected=pin;
  if(tls&&expected==null)throw failed("Este servidor ainda não foi pareado.",null);
  PinnedTrust trust=new PinnedTrust(expected);Socket socket=new Socket();live.add(socket);Socket s=socket;String stage="connect";
  try{
   if(closed)throw new IOException("closed");
   socket.connect(new InetSocketAddress(host,tls?https:http),CONNECT_MS);socket.setTcpNoDelay(true);socket.setSoTimeout(readMs);
   if(tls){
    SSLContext c=SSLContext.getInstance("TLS");c.init(new KeyManager[]{new ClientKey(identity)},new TrustManager[]{trust},null);
    SSLSocket t=(SSLSocket)c.getSocketFactory().createSocket(socket,host,https,true);s=t;t.startHandshake();
    if(!t.getSession().getPeerCertificates()[0].equals(expected)){trust.mismatch=true;throw new SSLException("pin");}
   }
   stage="request";
   if(!query.contains("uniqueid="))query="uniqueid=0123456789ABCDEF"+(query.isEmpty()?"":"&"+query);
   String name=host.contains(":")?"["+host+"]":host;
   OutputStream out=s.getOutputStream();
   out.write(("GET "+path+"?"+query+" HTTP/1.1\r\nHost: "+name+":"+(tls?https:http)+"\r\nUser-Agent: PocketLink\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));out.flush();
   if(sent!=null)sent.run();
   return parse(body(s.getInputStream()));
  }catch(IOException e){
   if(trust.mismatch)throw new StreamException(StreamException.Kind.IDENTITY,"A identidade do servidor de streaming mudou.",e);
   throw new StreamException(StreamException.Kind.ROUTE,closed?"Conexão cancelada.":stage.equals("connect")?"Sem resposta em "+host+", porta TCP "+(tls?https:http)+".":"O servidor de streaming parou de responder.",e);
  }catch(GeneralSecurityException e){throw new StreamException(StreamException.Kind.HOST,"TLS indisponível.",e);
  }finally{live.remove(socket);try{s.close();}catch(IOException ignored){}try{socket.close();}catch(IOException ignored){}}
 }
 private static byte[] body(InputStream raw)throws IOException{
  InputStream in=new BufferedInputStream(raw);String status=line(in);
  if(!status.matches("HTTP/1\\.[01] 200( .*)?"))throw new IOException("HTTP "+status);
  long length=-1;boolean chunked=false;
  for(String h;!(h=line(in)).isEmpty();){String l=h.toLowerCase(Locale.ROOT);
   if(l.startsWith("content-length:"))try{length=Long.parseLong(l.substring(15).trim());}catch(NumberFormatException e){throw new IOException("length");}
   if(l.startsWith("transfer-encoding:")&&l.contains("chunked"))chunked=true;}
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  if(chunked)for(;;){long n;try{n=Long.parseLong(line(in).split(";")[0].trim(),16);}catch(NumberFormatException e){throw new IOException("chunk");}if(n==0)break;copy(in,out,n);line(in);}
  else copy(in,out,length);
  return out.toByteArray();
 }
 private static String line(InputStream in)throws IOException{StringBuilder s=new StringBuilder();for(int c;(c=in.read())!='\n';){if(c<0||s.length()>8192)throw new EOFException();if(c!='\r')s.append((char)c);}return s.toString();}
 private static void copy(InputStream in,ByteArrayOutputStream out,long n)throws IOException{
  if(n>MAX_BODY)throw new IOException("size");byte[] b=new byte[8192];
  while(n!=0){int r=in.read(b,0,n<0?b.length:(int)Math.min(n,b.length));if(r<0){if(n>0)throw new EOFException();return;}out.write(b,0,r);if(out.size()>MAX_BODY)throw new IOException("size");if(n>0)n-=r;}
 }
 private static Element parse(byte[] xml)throws StreamException,Status{
  String s=new String(xml,StandardCharsets.UTF_8);Element root;
  try{
   if(s.contains("<!"))throw new IOException("DTD"); // no entities: portable equivalent of disallow-doctype-decl
   root=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(xml)).getDocumentElement();
   int code=(int)Long.parseLong(root.getAttribute("status_code"));
   if(code!=200)throw new Status(code,root.getAttribute("status_message"));
  }catch(Status e){throw e;}catch(Exception e){throw new StreamException(StreamException.Kind.HOST,"Resposta inválida do servidor de streaming.",e);}
  return root;
 }
 private static String text(Element e,String tag){NodeList n=e.getElementsByTagName(tag);return n.getLength()==0?null:n.item(0).getTextContent().trim();}
 private static String need(Element e,String tag)throws StreamException{String t=text(e,tag);if(t==null||t.isEmpty())throw new StreamException(StreamException.Kind.HOST,"Resposta incompleta do servidor de streaming.");return t;}
 private static int number(Element e,String tag)throws StreamException{try{return Integer.parseInt(need(e,tag));}catch(NumberFormatException x){throw new StreamException(StreamException.Kind.HOST,"Resposta inválida do servidor de streaming.",x);}}

 private static final class PinnedTrust extends X509ExtendedTrustManager {
  final X509Certificate pin;volatile boolean mismatch;
  PinnedTrust(X509Certificate pin){this.pin=pin;}
  private void check(X509Certificate[] chain)throws CertificateException{
   if(pin==null||chain==null||chain.length==0||!MessageDigest.isEqual(pin.getEncoded(),chain[0].getEncoded())){mismatch=true;throw new CertificateException("Certificado diferente do pareado");}
  }
  public void checkServerTrusted(X509Certificate[] c,String a)throws CertificateException{check(c);}
  public void checkServerTrusted(X509Certificate[] c,String a,Socket s)throws CertificateException{check(c);}
  public void checkServerTrusted(X509Certificate[] c,String a,SSLEngine e)throws CertificateException{check(c);}
  public void checkClientTrusted(X509Certificate[] c,String a)throws CertificateException{throw new CertificateException();}
  public void checkClientTrusted(X509Certificate[] c,String a,Socket s)throws CertificateException{throw new CertificateException();}
  public void checkClientTrusted(X509Certificate[] c,String a,SSLEngine e)throws CertificateException{throw new CertificateException();}
  public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
 }
 private static final class ClientKey extends X509ExtendedKeyManager {
  final StreamIdentity id;ClientKey(StreamIdentity id){this.id=id;}
  public String chooseClientAlias(String[] types,Principal[] issuers,Socket s){for(String t:types)if("RSA".equals(t))return "client";return null;}
  public String chooseEngineClientAlias(String[] types,Principal[] issuers,SSLEngine e){return chooseClientAlias(types,issuers,null);}
  public String[] getClientAliases(String type,Principal[] issuers){return "RSA".equals(type)?new String[]{"client"}:null;}
  public X509Certificate[] getCertificateChain(String alias){return new X509Certificate[]{id.certificate};}
  public PrivateKey getPrivateKey(String alias){return id.key;}
  public String[] getServerAliases(String type,Principal[] issuers){return null;}
  public String chooseServerAlias(String type,Principal[] issuers,Socket s){return null;}
 }
}
