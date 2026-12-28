package app.cyberdeck;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.concurrent.*;

/** Linux command line client made of the app's own pairing, session and input classes. See README.md. */
public class StreamProbe {
 static final class Usage extends RuntimeException {Usage(String m){super(m);}}
 static final Map<String,Integer> NAMES=new HashMap<>();
 static {Object[] n={"Return",0xff0d,"Tab",0xff09,"Escape",0xff1b,"BackSpace",0xff08,"Delete",0xffff,"Left",0xff51,"Up",0xff52,"Right",0xff53,"Down",0xff54,"Home",0xff50,"End",0xff57,"Super",0xffeb,"space",32};
  for(int i=0;i<n.length;i+=2)NAMES.put((String)n[i],(Integer)n[i+1]);for(int f=1;f<=12;f++)NAMES.put("F"+f,0xffbe+f-1);}
 static int symbol(String s){Integer n=NAMES.get(s);if(n!=null)return n;if(s.codePointCount(0,s.length())!=1)throw new Usage("tecla desconhecida: "+s);int cp=s.codePointAt(0);return cp<256?cp:0x01000000|cp;}

 public static void main(String[] a)throws Exception{
  try{System.exit(run(a));}
  catch(Usage e){System.err.println("uso inválido: "+e.getMessage());System.exit(2);}
  catch(StreamException e){System.out.println("{\"ok\":false,\"kind\":\""+e.kind+"\",\"notPaired\":"+e.notPaired+",\"message\":\""+e.getMessage()+"\"}");if(System.getenv("CYBERDECK_STREAM_LOG")!=null)e.printStackTrace();System.exit(3);}
 }
 static int run(String[] a)throws Exception{
  if(a.length==0||!Arrays.asList("pair","info","stream","quit").contains(a[0]))throw new Usage("comando: pair | info | stream | quit");
  Map<String,String> o=new HashMap<>();List<String> actions=new ArrayList<>();
  for(int i=1;i<a.length;i+=2){if(i+1==a.length||!a[i].startsWith("--"))throw new Usage(a[i]);if(a[i].equals("--do"))actions.add(a[i+1]);else o.put(a[i].substring(2),a[i+1]);}
  for(String k:o.keySet())if(!Arrays.asList("host","state","device","approver","ssh-user","ssh-port","ssh-pin","seconds","out","size","pcm").contains(k))throw new Usage("--"+k);
  for(String t:actions)act(null,null,t); // validate before touching the network
  String host=need(o,"host");Path state=Paths.get(need(o,"state"));
  if(!Files.isDirectory(state))Files.createDirectories(state,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
  Path cert=state.resolve("client.der"),key=state.resolve("client.pk8"),pinFile=state.resolve("server-"+host.replaceAll("[^A-Za-z0-9.-]","_")+".der");
  StreamIdentity id;
  if(Files.exists(cert))id=StreamIdentity.restore(Files.readAllBytes(cert),Files.readAllBytes(key));
  else{id=StreamIdentity.generate();Files.createFile(key,PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));Files.write(key,id.key.getEncoded());Files.write(cert,id.certificate.getEncoded());}
  X509Certificate pin=Files.exists(pinFile)?StreamIdentity.parse(Files.readAllBytes(pinFile)):null;
  StreamHost client=new StreamHost(host,StreamHost.HTTP,StreamHost.HTTPS,id,pin);
  if(a[0].equals("pair")){
   long t=System.nanoTime();
   X509Certificate server=StreamPairing.run(client,o.getOrDefault("device","Cyberdeck-Probe"),pin,approver(o,host));
   Files.write(pinFile,server.getEncoded());
   System.out.println("{\"ok\":true,\"paired\":true,\"ms\":"+(System.nanoTime()-t)/1000000+",\"server_sha256\":\""+hash(server)+"\"}");return 0;
  }
  if(a[0].equals("info")){StreamHost.Info i=client.info();System.out.println("{\"ok\":true,\"paired\":"+i.paired+",\"running\":"+i.running+",\"codecs\":"+i.codecs+",\"version\":\""+i.appVersion+"\"}");return 0;}
  if(a[0].equals("quit")){client.quit();System.out.println("{\"ok\":true}");return 0;}
  return stream(client,o,actions);
 }
 static int stream(StreamHost client,Map<String,String> o,List<String> actions)throws Exception{
  int seconds=Integer.parseInt(o.getOrDefault("seconds","10"));Path out=Paths.get(need(o,"out"));
  String[] wh=o.getOrDefault("size","1080").split("x");int wide=Integer.parseInt(wh[0]),tall=Integer.parseInt(wh[wh.length-1]);long begin=System.nanoTime();
  StreamHost.Launch launch=client.open(wide,tall,30,StreamNative.launchQuery());
  long[] n=new long[4];int[] size=new int[3];CountDownLatch first=new CountDownLatch(1),over=new CountDownLatch(1);StreamException[] reason=new StreamException[1];
  int[] sound=new int[3];
  try(OutputStream file=new BufferedOutputStream(Files.newOutputStream(out));OutputStream raw=o.containsKey("pcm")?new BufferedOutputStream(Files.newOutputStream(Paths.get(o.get("pcm")))):OutputStream.nullOutputStream()){
   StreamSession session=new StreamSession(new StreamSession.Video(){
    public int setup(int w,int h,int fps){size[0]=w;size[1]=h;size[2]=fps;return 0;}
    public int frame(byte[] d,int length,int sps,int pps,boolean idr,long us){
     if(n[0]==0&&(!idr||sps==0||pps==0))return StreamNative.NEED_IDR;
     try{file.write(d,0,length);}catch(IOException e){throw new UncheckedIOException(e);}
     if(n[0]++==0)n[3]=(System.nanoTime()-begin)/1000000;if(idr)n[1]++;n[2]+=length;first.countDown();return 0;}
   },new StreamSession.Audio(){
    public void open(int rate,int channels){sound[0]=rate;sound[1]=channels;}
    public void play(short[] pcm,int frames){
     byte[] b=new byte[frames*sound[1]*2];java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcm,0,frames*sound[1]);
     try{raw.write(b);}catch(IOException e){throw new UncheckedIOException(e);}sound[2]+=frames;}
   },new StreamSession.Events(){public void started(){}public void ended(StreamException e){reason[0]=e;first.countDown();over.countDown();}});
   Thread hook=new Thread(session::close);Runtime.getRuntime().addShutdownHook(hook); // Ctrl-C also releases keys
   session.start(launch);
   first.await(20,TimeUnit.SECONDS);
   if(reason[0]==null&&n[0]>0){Thread.sleep(700);StreamInput text=new StreamInput(new StreamNative(),true);for(String t:actions){act(session.input,text,t);Thread.sleep(200);}over.await(seconds,TimeUnit.SECONDS);}
   session.close();Runtime.getRuntime().removeShutdownHook(hook);
  }
  if(reason[0]!=null)throw reason[0];
  if(n[0]==0)throw new StreamException(StreamException.Kind.CAPTURE,"Nenhum quadro em 20 s.");
  System.out.println("{\"ok\":true,\"frames\":"+n[0]+",\"idr\":"+n[1]+",\"bytes\":"+n[2]+",\"first_frame_ms\":"+n[3]+",\"negotiated\":\""+size[0]+"x"+size[1]+"x"+size[2]+"\",\"audio\":\""+sound[0]+"x"+sound[1]+"\",\"audio_ms\":"+(sound[0]==0?0:sound[2]*1000L/sound[0])+",\"actions\":"+actions.size()+",\"out\":\""+out+"\"}");return 0;
 }
 /** move:DX,DY  click:1|2|4  scroll:CLICKS  key:[ctrl+][shift+][super+]KEY  type:TEXT (key events)  utf8:TEXT (text events)  wait:MS */
 static void act(StreamInput in,StreamInput text,String t)throws Exception{
  int c=t.indexOf(':');if(c<0)throw new Usage(t);String v=t.substring(c+1);
  switch(t.substring(0,c)){
   case "move":{String[] p=v.split(",");double x=Double.parseDouble(p[0]),y=Double.parseDouble(p[1]);if(in!=null)in.move(x,y);return;}
   case "click":{int b=Integer.parseInt(v);if(b!=1&&b!=2&&b!=4)throw new Usage(t);if(in!=null)in.click(b);return;}
   case "scroll":{int n=Integer.parseInt(v);if(in!=null)in.scroll(n);return;}
   case "wait":{int ms=Integer.parseInt(v);if(in!=null)Thread.sleep(ms);return;}
   case "key":{boolean ctrl=false,shift=false,sup=false;for(;;){if(v.startsWith("ctrl+")){ctrl=true;v=v.substring(5);}else if(v.startsWith("shift+")){shift=true;v=v.substring(6);}else if(v.startsWith("super+")){sup=true;v=v.substring(6);}else break;}
    int s=symbol(v);if(in!=null)in.keys(new int[]{s},ctrl,shift,sup);return;}
   case "type":case "utf8":{for(int cp:v.codePoints().toArray())if(in!=null){(t.startsWith("utf8")?text:in).keys(new int[]{cp<256?cp:0x01000000|cp},false,false,false);Thread.sleep(30);}return;}
   default:throw new Usage(t);
  }
 }
 static StreamPairing.Approver approver(Map<String,String> o,String host)throws Exception{
  if(o.containsKey("approver")){
   Process[] p=new Process[1];
   return new StreamPairing.Approver(){ // program gets exactly two arguments, no shell
    public int approve(String pin,String device)throws Exception{p[0]=new ProcessBuilder(o.get("approver"),pin,device).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.INHERIT).start();return p[0].waitFor();}
    public void cancel(){if(p[0]!=null)p[0].destroy();}};
  }
  String password=System.getenv("CYBERDECK_SSH_PASSWORD");if(password==null)throw new Usage("use --approver PROGRAMA, ou --ssh-user/--ssh-pin com CYBERDECK_SSH_PASSWORD");
  Ssh ssh=new Ssh(host,Integer.parseInt(o.getOrDefault("ssh-port","22")),need(o,"ssh-user"),password,need(o,"ssh-pin"));ssh.connect();return StreamPairing.over(ssh);
 }
 static String need(Map<String,String> o,String k){String v=o.get(k);if(v==null)throw new Usage("falta --"+k);return v;}
 static String hash(X509Certificate c)throws Exception{return FakeGameStream.hex(java.security.MessageDigest.getInstance("SHA-256").digest(c.getEncoded())).toLowerCase();}
}
