package app.pocket;
import java.security.cert.X509Certificate;
import java.util.*;

/** Pairing, certificate pinning and session launch against the loopback fake server. */
public class StreamPairCheck {
 interface Attempt{Object run()throws Exception;}
 static StreamException fails(StreamException.Kind kind,Attempt a)throws Exception{
  try{a.run();}catch(StreamException e){if(e.kind!=kind)throw new AssertionError("esperado "+kind+", veio "+e.kind+": "+e.getMessage(),e);return e;}
  throw new AssertionError("deveria falhar com "+kind);
 }
 static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 static StreamHost host(FakeGameStream s,StreamIdentity id,X509Certificate pin){return new StreamHost("127.0.0.1",s.http.getLocalPort(),s.https.getLocalPort(),id,pin);}
 static StreamPairing.Approver guest(FakeGameStream s){return new StreamPairing.Approver(){public int approve(String p,String d)throws Exception{return s.guest(p,d);}public void cancel(){}};}
 static StreamHost.Launch open(StreamHost h)throws Exception{return h.open(1080,1080,30,"&corever=1");}
 public static void main(String[] args)throws Exception{
  StreamIdentity client=StreamIdentity.generate(),server=StreamIdentity.generate(),other=StreamIdentity.generate();
  // client identity
  client.certificate.verify(client.certificate.getPublicKey());client.certificate.checkValidity();
  check(new String(client.pem(),"US-ASCII").matches("(?s)-----BEGIN CERTIFICATE-----\n([A-Za-z0-9+/=]{1,64}\n)+-----END CERTIFICATE-----\n"),"PEM");
  StreamIdentity copy=StreamIdentity.restore(client.certificate.getEncoded(),client.key.getEncoded());check(copy.certificate.equals(client.certificate),"restore");
  try{StreamIdentity.restore(client.certificate.getEncoded(),other.key.getEncoded());throw new AssertionError("par trocado aceito");}catch(java.security.GeneralSecurityException expected){}

  try(FakeGameStream s=new FakeGameStream(server)){
   // HTTPS is refused locally while there is no pinned certificate
   fails(StreamException.Kind.PAIRING,()->host(s,client,null).info());check(s.requests.isEmpty(),"contato sem pin");
   // guest refuses: fail quickly, and the next attempt is not blocked by the stale session
   long t=System.nanoTime();fails(StreamException.Kind.PAIRING,()->StreamPairing.run(host(s,client,null),"PocketLink-A",null,new StreamPairing.Approver(){public int approve(String p,String d){return 1;}public void cancel(){}}));
   check(System.nanoTime()-t<5_000_000_000L,"recusa lenta");for(int i=0;i<100&&s.pending.isEmpty();i++)Thread.sleep(10);check(s.pending.size()==1,"sessão pendente esperada"); // left behind on purpose: later attempts must not collide with it
   // guest types another PIN
   fails(StreamException.Kind.PAIRING,()->StreamPairing.run(host(s,client,null),"PocketLink-A",null,new StreamPairing.Approver(){public int approve(String p,String d)throws Exception{return s.guest(p.equals("0000")?"0001":"0000",d);}public void cancel(){}}));
   check(s.authorized.isEmpty(),"PIN errado autorizou");
   // a server that cannot prove possession of the certificate key, or of the PIN
   s.signer=other.key;fails(StreamException.Kind.PAIRING,()->StreamPairing.run(host(s,client,null),"PocketLink-A",null,guest(s)));s.signer=server.key;
   s.lieAboutHash=true;fails(StreamException.Kind.PAIRING,()->StreamPairing.run(host(s,client,null),"PocketLink-A",null,guest(s)));s.lieAboutHash=false;
   check(s.authorized.isEmpty(),"cliente autorizado por servidor falso");
   // argument validation happens before any traffic
   int before=s.requests.size();for(String bad:new String[]{"","a b","x;id","$(id)","é","a".repeat(36)})try{StreamPairing.run(host(s,client,null),bad,null,guest(s));throw new AssertionError(bad);}catch(IllegalArgumentException expected){}
   check(s.requests.size()==before,"nome inválido gerou tráfego");

   // success: the guest call returns only after the handshake, so it must run concurrently
   String[] seen=new String[2];StreamHost h=host(s,client,null);
   X509Certificate pin=StreamPairing.run(h,"PocketLink-A",null,new StreamPairing.Approver(){public int approve(String p,String d)throws Exception{seen[0]=p;seen[1]=d;return s.guest(p,d);}public void cancel(){}});
   check(pin.equals(server.certificate)&&seen[0].matches("[0-9]{4}")&&seen[1].matches("PocketLink-A-[0-9a-f]{4}"),"pareamento");
   check(s.requests.stream().noneMatch(r->r.contains("phrase=pairchallenge")&&r.startsWith("http ")),"desafio final fora do TLS");
   check(s.requests.stream().noneMatch(r->r.contains("pin=")||r.contains("="+seen[0]+"&")),"PIN na rede");
   StreamHost paired=host(s,client,pin);check(paired.info().paired,"não pareado");

   // launch; whatever runs is ended first, so the new size always applies
   StreamHost.Launch l=open(paired);check(l.sessionUrl.equals("rtspenc://127.0.0.1:48010")&&l.appVersion.equals("7.1.431.-1")&&l.codecs==1&&l.key.length==16&&l.iv.length==16,"launch");
   String req=s.requests.get(s.requests.size()-1);check(req.contains("/launch?")&&req.contains("appid=881448767")&&req.contains("mode=1080x1080x30")&&req.contains("rikey="+FakeGameStream.hex(l.key))&&req.contains("rikeyid="+java.nio.ByteBuffer.wrap(l.iv).getInt())&&req.contains("&corever=1"),req);
   int m=s.requests.size();StreamHost.Launch l2=paired.open(720,720,30,"");String again=String.join("\n",s.requests.subList(m,s.requests.size()));
   check(again.indexOf("/cancel?")>0&&again.indexOf("mode=720x720x30")>again.indexOf("/cancel?")&&!again.contains("/resume?")&&!Arrays.equals(l.key,l2.key)&&l2.width==720,again);
   s.running=7;int n=s.requests.size();open(paired);String tail=String.join("\n",s.requests.subList(n,s.requests.size()));check(tail.indexOf("/cancel?")>0&&tail.indexOf("/launch?")>tail.indexOf("/cancel?")&&!tail.contains("/resume?"),tail);
   s.running=0;s.launchError="<root status_code=\"503\" status_message=\"Failed to initialize video capture/encoding. Is a display connected and turned on?\"><gamesession>0</gamesession></root>";fails(StreamException.Kind.CAPTURE,()->open(paired));s.launchError=null;
   String apps=s.apps;s.apps="<App><AppTitle>Steam</AppTitle><ID>3</ID></App>";fails(StreamException.Kind.HOST,()->open(paired));s.apps=apps;

   // a client the server does not know (certificate still pinned): asks to pair again
   StreamException unknown=fails(StreamException.Kind.PAIRING,()->open(host(s,other,pin)));check(unknown.notPaired,"notPaired");
   // re-pairing must meet the same server certificate
   fails(StreamException.Kind.IDENTITY,()->StreamPairing.run(host(s,other,null),"PocketLink-B",client.certificate,guest(s)));

   // another certificate on the same address: rejected in the handshake, no request reaches it, no fallback
   int port=s.https.getLocalPort();s.https.close();
   try(FakeGameStream evil=new FakeGameStream(other,port)){
    evil.authorized.add(FakeGameStream.hex(client.certificate.getEncoded()));
    fails(StreamException.Kind.IDENTITY,()->host(s,client,pin).info());fails(StreamException.Kind.IDENTITY,()->open(host(s,client,pin)));
    check(evil.requests.isEmpty(),"requisição enviada a servidor com certificado trocado");
   }
   fails(StreamException.Kind.ROUTE,()->host(s,client,pin).info());
   // close() unblocks a pairing that waits for the PIN
   StreamHost waiting=host(s,client,null);new Thread(()->{try{Thread.sleep(300);}catch(InterruptedException e){}waiting.close();}).start();t=System.nanoTime();
   try{waiting.pair("1234","PocketLink-C",()->{});throw new AssertionError();}catch(StreamException expected){}check(System.nanoTime()-t<3_000_000_000L,"cancelamento lento");
  }
  // guest command: exactly the contract, no shell metacharacters
  check(StreamPairing.command("0042","PocketLink-A_1").equals("$HOME/.local/bin/pocketlink-pair 0042 PocketLink-A_1"),"comando");
  for(String[] bad:new String[][]{{"12345","a"},{"12a4","a"},{"1234","a;b"},{"1234",""},{"１２３４","a"},{"1234","a\n"}})try{StreamPairing.command(bad[0],bad[1]);throw new AssertionError(bad[0]+bad[1]);}catch(IllegalArgumentException expected){}
  check(StreamPairing.deviceName("SM-G991B / Galaxy (é)").matches("PocketLink-[A-Za-z0-9_-]{1,24}"),"nome do aparelho");check(StreamPairing.deviceName(null).equals("PocketLink"),"nome padrão");
  // stream key is sealed to its own context, separate from SSH passwords
  javax.crypto.spec.SecretKeySpec k=new javax.crypto.spec.SecretKeySpec(new byte[32],"AES");String sealed=SecretBox.sealStreamKey(k,client.certificate.getEncoded(),"segredo");
  check(SecretBox.openStreamKey(k,client.certificate.getEncoded(),sealed).equals("segredo"),"selo");
  try{SecretBox.openStreamKey(k,other.certificate.getEncoded(),sealed);throw new AssertionError("contexto trocado");}catch(java.security.GeneralSecurityException expected){}
  System.out.println("PASS streaming: pareamento, PIN errado, servidor falso, certificado fixado, retomada/cancelamento e comando do convidado");
 }
}
