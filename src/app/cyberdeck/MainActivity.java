package app.cyberdeck;
import android.app.*;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
 static final int BG=0xff000000, FG=0xfff5f5f6, MUTED=0xffa0a0a8, ERROR=0xffff6b6b;
 LinearLayout layout; EditText host,port,user,password; TextView status; Button terminal; Ssh session; volatile int generation; boolean active,connecting,onHome,toStream;
 SavedPasswords passwords; CheckBox remember; StreamStore streams; StreamView stream; volatile StreamHost streamHost;
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);} SharedPreferences profile(){return getSharedPreferences("vm",MODE_PRIVATE);}
 @Override public void onCreate(Bundle b){wear(Skin.find(getSharedPreferences("skin-v1",MODE_PRIVATE).getString("id",null)));super.onCreate(b);passwords=new SavedPasswords(this);streams=new StreamStore(this); migrateDesktopData();getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);home();}
 TextView text(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextColor(color);v.setTextSize(size);return v;}
 void header(String s){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);lp.bottomMargin=dp(6);layout.addView(new Motif.Header(this,s),lp);}
 void tagged(String s){layout.addView(new Motif.Tagged(this,s));}
 void ornament(int kind,int color,int height){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(height));lp.topMargin=dp(8);lp.bottomMargin=dp(8);layout.addView(new Motif(this,kind,color),lp);}
 /** One family of buttons, four roles; see Plate. */
 Button as(int kind,Button b){
  ((Plate)((android.graphics.drawable.LayerDrawable)b.getBackground()).getDrawable(0)).kind=kind;b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  b.setPadding(dp(18),dp(8),dp(kind==Plate.SOLID?62:kind==Plate.NAV?52:18),dp(8));
  if(kind==Plate.SOLID)b.setTextColor(new android.content.res.ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{Skin.now.light,Skin.inkOn(Skin.now.light)}));
  if(kind==Plate.DANGER)b.setTextColor(ERROR);
  return b;
 }
 void label(String s,int size,int color){TextView t=text(s,size,color);t.setPadding(0,dp(9),0,dp(2));layout.addView(t);}
 EditText field(String title,String id,String def,int type){label(title,14,MUTED);EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(type);e.setTextColor(FG);Plate box=new Plate();box.density(getResources());box.kind=Plate.FIELD;e.setBackground(box);e.setPadding(dp(14),dp(13),dp(14),dp(13));e.setText(id==null?"":profile().getString(id,def));e.setSaveEnabled(false);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);layout.addView(e);return e;}
 Button button(String caption){Button b=new Button(this);b.setText(caption);return b;}
 void page(){ScrollView scroll=new ScrollView(this);scroll.setBackground(new Chassis(getResources().getDisplayMetrics().density,false));scroll.setFillViewport(true);layout=new LinearLayout(this);layout.setOrientation(1);layout.setFocusableInTouchMode(true);layout.setPadding(dp(26),dp(28),dp(26),dp(40));scroll.addView(layout);setContentView(scroll); }
 void home(){
  active=false;connecting=false;onHome=true;getWindow().getDecorView().setSystemUiVisibility(0);page();
  TextView brand=text("CYBERDECK  //  "+version(),14,Skin.now.mark);brand.setLetterSpacing(.12f);layout.addView(brand);ornament(Motif.CHEVRONS,Skin.now.accent,12);header("Conexões");
  Button add=as(Plate.SOLID,button("+  Nova conexão"));
  LinearLayout.LayoutParams addSpace=new LinearLayout.LayoutParams(-1,-2);addSpace.topMargin=dp(18);addSpace.bottomMargin=dp(6);layout.addView(add,addSpace);add.setOnClickListener(v->form(null));
  Button look=button("Tema: "+Skin.now.name);look.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);look.setPadding(dp(18),dp(10),dp(14),dp(10));
  look.setCompoundDrawablesRelative(null,null,new SkinSwatch(getResources().getDisplayMetrics().density,Skin.now),null);
  LinearLayout.LayoutParams gap=new LinearLayout.LayoutParams(-1,-2);gap.bottomMargin=dp(20);layout.addView(look,gap);look.setOnClickListener(v->themes());
  ornament(Motif.CHECKER,Skin.tone(Skin.now.accent,-.45f),8);listFavorites();soundNote();
 }
 /** Views read the style when created, so callers rebuild the page after this. */
 void wear(Skin s){Skin.now=s;setTheme(getResources().getIdentifier("Skin_"+s.id,"style",getPackageName()));}
 void themes(){
  onHome=false;page();backButton();header("Tema");
  for(Skin s:Skin.ALL){
   Button item=button("");android.text.SpannableStringBuilder t=new android.text.SpannableStringBuilder(s.name+(s==Skin.now?"  ·  em uso":"")+"\n"+s.note);
   int from=t.length()-s.note.length();t.setSpan(new android.text.style.RelativeSizeSpan(.8f),from,t.length(),0);t.setSpan(new android.text.style.ForegroundColorSpan(MUTED),from,t.length(),0);
   item.setText(t);item.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);item.setPadding(dp(18),dp(12),dp(14),dp(12));
   item.setCompoundDrawablesRelative(null,null,new SkinSwatch(getResources().getDisplayMetrics().density,s),null);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);layout.addView(item,lp);
   item.setOnClickListener(v->{getSharedPreferences("skin-v1",MODE_PRIVATE).edit().putString("id",s.id).apply();wear(s);themes();});
  }
 }
 String version(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException e){return "";}}
 /** Name over address, so two machines are told apart without opening them. */
 CharSequence entry(String name){
  String address;try{Favorites f=Favorites.decode(favs().getString(name,""));address=f.user+"@"+f.host;}catch(IllegalArgumentException e){return name;}
  android.text.SpannableStringBuilder s=new android.text.SpannableStringBuilder(name+"\n"+address);int from=name.length()+1;
  s.setSpan(new android.text.style.RelativeSizeSpan(.78f),from,s.length(),0);s.setSpan(new android.text.style.TypefaceSpan("monospace"),from,s.length(),0);s.setSpan(new android.text.style.ForegroundColorSpan(MUTED),from,s.length(),0);
  return s;
 }
 void listFavorites(){
  String[] names=favs().getAll().keySet().toArray(new String[0]);java.util.Arrays.sort(names,String.CASE_INSENSITIVE_ORDER);
  if(names.length==0){label("Nenhuma conexão salva.",15,MUTED);return;}
  for(String name:names){Button item=as(Plate.NAV,button(""));item.setText(entry(name));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);layout.addView(item,lp);item.setOnClickListener(v->openFavorite(name));}
 }
 void backButton(){Button b=button("‹  Voltar");layout.addView(b,new LinearLayout.LayoutParams(-2,-2));b.setOnClickListener(v->onBackPressed());}
 void form(Favorites current){
  onHome=false;page();backButton();header(current==null?"Nova conexão":"Editar conexão");
  EditText name=field("Nome",null,"",1);name.setHint("Ex.: VM de viagem");
  host=field("Host ou IP da VM",current==null&&!favs().getAll().isEmpty()?null:"host","",17);user=field("Usuário SSH",current==null&&!favs().getAll().isEmpty()?null:"user","",1);
  Button extra=as(Plate.LINE,button("Configurações avançadas  ›"));layout.addView(extra);int first=layout.getChildCount();
  port=field("Porta SSH","port","22",2);
  if(current!=null){name.setText(current.name);host.setText(current.host);user.setText(current.user);port.setText(current.port);}else if(!favs().getAll().isEmpty())port.setText("22");
  View[] advanced=new View[2];for(int i=0;i<advanced.length;i++){advanced[i]=layout.getChildAt(first+i);advanced[i].setVisibility(View.GONE);}
  extra.setOnClickListener(v->{boolean open=advanced[0].getVisibility()!=View.VISIBLE;for(View item:advanced)item.setVisibility(open?View.VISIBLE:View.GONE);extra.setText(open?"Configurações avançadas  ⌄":"Configurações avançadas  ›");});
  Button save=as(Plate.SOLID,button("Salvar conexão"));layout.addView(save);status=text("",15,ERROR);layout.addView(status);
  save.setOnClickListener(v->{try{
   String h=val(host),p=Integer.toString(number(port)),u=val(user);boolean sameHost=current!=null&&current.host.equals(h);
   String pin=sameHost&&current.port.equals(p)?current.pin:"";
   Favorites f=new Favorites(val(name),h,p,u,pin);
   if(favs().contains(f.name)&&(current==null||!current.name.equals(f.name))){status.setText("Já existe uma conexão com esse nome.");return;}
   SharedPreferences.Editor e=favs().edit();if(current!=null&&!current.name.equals(f.name))e.remove(current.name);
   if(current!=null&&!current.encode().equals(f.encode()))passwords.forget(current.name);
   e.putString(f.name,f.encode()).apply();if(current!=null){dropUnusedPairing(current.host);if(!current.name.equals(f.name))sizes().edit().putInt(f.name,resolution(current.name)).remove(current.name).apply();}hideKeyboard(name);home();
  }catch(IllegalArgumentException e){status.setText(e.getMessage());}});
 }
 void choose(Favorites f,String notice){
  active=false;connecting=false;onHome=false;getWindow().getDecorView().setSystemUiVisibility(0);page();backButton();header(f.name);tagged(f.user+"@"+f.host);
  if(notice!=null)label(notice,15,ERROR);
  Button ssh=as(Plate.SOLID,button("Terminal SSH")),desktop=as(Plate.SOLID,button("Desktop · Streaming (beta)")),edit=as(Plate.NAV,button("Editar conexão")),remove=as(Plate.DANGER,button("Excluir conexão"));
  Button size=as(Plate.NAV,button("Resolução: "+Resolution.label(resolution(f.name))));
  layout.addView(ssh);layout.addView(desktop);ornament(Motif.CHECKER,Skin.tone(Skin.now.accent,-.45f),8);layout.addView(size);layout.addView(edit);size.setOnClickListener(v->pickResolution(f));
  if(passwords.has(f.name)){Button forget=as(Plate.LINE,button("Esquecer senhas salvas"));layout.addView(forget);forget.setOnClickListener(v->{passwords.forget(f.name);choose(f);});}
  if(streams.paired(f.host)){Button unpair=as(Plate.LINE,button("Esquecer pareamento do streaming"));layout.addView(unpair);unpair.setOnClickListener(v->{streams.forget(f.host);choose(f);});}
  layout.addView(remove);soundNote();
  ssh.setOnClickListener(v->credentials(f,false));desktop.setOnClickListener(v->streaming(f));edit.setOnClickListener(v->form(f));
  remove.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Excluir “"+f.name+"” deste celular?").setPositiveButton("Excluir",(a,b)->{passwords.forget(f.name);favs().edit().remove(f.name).apply();sizes().edit().remove(f.name).apply();dropUnusedPairing(f.host);home();}).setNegativeButton("Cancelar",null).show());
 }
 void choose(Favorites f){choose(f,null);}
 String lastSound;
 int volume(){android.media.AudioManager m=(android.media.AudioManager)getSystemService(AUDIO_SERVICE);return 100*m.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)/Math.max(1,m.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC));}
 void soundNote(){if(lastSound!=null)label("Som da última sessão: "+lastSound,14,MUTED);}
 SharedPreferences sizes(){return getSharedPreferences("resolution-v1",MODE_PRIVATE);}
 int resolution(String name){int n=sizes().getInt(name,Resolution.DEFAULT);return Resolution.valid(n)?n:Resolution.DEFAULT;}
 void setResolution(Favorites f,int side){sizes().edit().putInt(f.name,side).apply();choose(f);}
 void pickResolution(Favorites f){
  int now=resolution(f.name),n=Resolution.PRESETS.length,checked=n;String[] items=new String[n+1];
  for(int i=0;i<n;i++){items[i]=Resolution.label(Resolution.PRESETS[i]);if(Resolution.PRESETS[i]==now)checked=i;}
  items[n]=checked==n?Resolution.label(now):"Personalizada…";
  new AlertDialog.Builder(this).setTitle("Resolução do desktop").setSingleChoiceItems(items,checked,(d,i)->{d.dismiss();if(i<n)setResolution(f,Resolution.PRESETS[i]);else customResolution(f);}).setNegativeButton("Cancelar",null).show();
 }
 void customResolution(Favorites f){
  EditText side=new EditText(this);side.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);side.setSingleLine(true);side.setText(String.valueOf(resolution(f.name)));side.selectAll();
  LinearLayout box=new LinearLayout(this);box.setPadding(dp(22),dp(4),dp(22),0);box.addView(side,new LinearLayout.LayoutParams(-1,-2));
  AlertDialog d=new AlertDialog.Builder(this).setTitle("Resolução do lado menor").setMessage("O outro lado acompanha o formato do celular. Use um número entre "+Resolution.MIN+" e "+Resolution.MAX+". Quanto maior, menores as letras.").setView(box).setPositiveButton("Usar",null).setNegativeButton("Cancelar",null).show();
  d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{int n=Resolution.parse(side.getText().toString());d.dismiss();setResolution(f,n);}catch(IllegalArgumentException e){side.setError(e.getMessage());}});
 }
 void dropUnusedPairing(String host){
  for(Object saved:favs().getAll().values())try{if(Favorites.decode((String)saved).host.equalsIgnoreCase(host))return;}catch(RuntimeException ignored){}
  streams.forget(host);
 }
 Favorites chosen;
 void credentials(Favorites f,boolean desktop){
  chosen=f;toStream=desktop;
  onHome=false;page();backButton();header(desktop?"Desktop":"Terminal SSH");tagged(f.name);
  if(desktop)label("O pareamento é feito uma única vez pela conexão SSH. Não há PIN para digitar.",14,MUTED);
  password=field("Senha SSH",null,"",129);remember=rememberBox("Salvar senha SSH neste celular",passwords.hasSsh(f.name));
  boolean unreadable=false;
  try{password.setText(passwords.get(f));}catch(Exception e){unreadable=true;}
  terminal=as(Plate.SOLID,button("Conectar"));layout.addView(terminal);terminal.setOnClickListener(v->start());
  status=text(unreadable?"Não foi possível recuperar a senha salva. Digite novamente.":"",15,Skin.now.light);layout.addView(status);
 }
 CheckBox rememberBox(String caption,boolean checked){CheckBox box=new CheckBox(this);box.setText(caption);box.setChecked(checked);layout.addView(box);return box;}
 void hideKeyboard(View field){((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(field.getWindowToken(),0);}
 String val(EditText e){return e.getText().toString().trim();} int number(EditText e){try{int n=Integer.parseInt(val(e));if(n>0&&n<65536)return n;}catch(NumberFormatException ignored){}throw new IllegalArgumentException("A porta deve estar entre 1 e 65535.");}
 void start(){
  if(connecting)return;
  final Favorites target=chosen;final boolean desktop=toStream;
  final boolean keepSsh=remember.isChecked();
  final String sshPassword=password.getText().toString();
  if(sshPassword.isEmpty()){status.setText("Informe a senha SSH.");return;}
  hideKeyboard(password);connecting=true;int token=++generation;terminal.setEnabled(false);status.setText("Conectando…");
  new Thread(()->{
   Ssh s=null;
   try{
    s=new Ssh(target.host,Integer.parseInt(target.port),target.user,sshPassword,target.pin);s.connect();
    final Ssh live=s;
    if(desktop){
     pairStream(target,live,token);
     final StreamHost.Launch launch=openStream(target,token);
     runOnUiThread(()->{
      if(token!=generation)return;
      if(keepSsh){try{passwords.save(target,sshPassword);}catch(Exception e){saveFailed();}}else passwords.forgetSsh(target.name);
      showStream(target,launch);
     });
     return;
    }
    runOnUiThread(()->{
     if(token!=generation){live.close();return;}
     session=live;
     try{
      if(keepSsh){try{passwords.save(target,sshPassword);}catch(Exception e){saveFailed();}}else passwords.forgetSsh(target.name);
      showSession(target.host,new TerminalView(this,live));
     }catch(RuntimeException e){disconnect();home();Toast.makeText(this,"Não foi possível abrir a sessão.",Toast.LENGTH_LONG).show();}
    });
   }catch(Exception|LinkageError e){
    if(s!=null)s.close();runOnUiThread(()->{
     if(token!=generation)return;connecting=false;terminal.setEnabled(true);
     if(e instanceof Ssh.UntrustedHost)confirmHost((Ssh.UntrustedHost)e,token);
     else if(e instanceof com.jcraft.jsch.JSchChangedHostKeyException)status.setText("A identidade do servidor mudou. Conexão bloqueada. Confira a máquina antes de recriar o favorito.");
     else if(e instanceof StreamException)status.setText(describe((StreamException)e));
     else if(e instanceof LinkageError)status.setText(NO_NATIVE);
     else status.setText("Falha na conexão SSH: "+e.getMessage());
    });
   }
  },"cyberdeck-connect").start();
 }
 static final String NO_NATIVE="O streaming precisa de um celular Android de 64 bits (arm64).";
 void streaming(Favorites f){
  boolean paired;try{paired=streams.pin(f.host)!=null;}catch(IllegalStateException e){choose(f,"Pareamento salvo ilegível. Use “Esquecer pareamento do streaming” e tente de novo.");return;}
  if(!paired){credentials(f,true);if(!f.pin.isEmpty()&&password.length()>0)start();return;}
  chosen=f;toStream=true;onHome=false;page();backButton();header("Desktop");tagged(f.name);ornament(Motif.LOADING,Skin.now.accent,18);
  status=text("Conectando…",15,Skin.now.light);layout.addView(status);openDesktop(f);
 }
 private void openDesktop(Favorites f){
  connecting=true;int token=++generation;
  new Thread(()->{
   try{
    final StreamHost.Launch launch=openStream(f,token);
    runOnUiThread(()->{if(token==generation)showStream(f,launch);});
   }catch(Exception|LinkageError e){runOnUiThread(()->{
    if(token!=generation)return;connecting=active=false;stream=null;upright();
    if(e instanceof StreamException&&((StreamException)e).notPaired){credentials(f,true);status.setText("A VM não reconhece mais este celular. Conecte por SSH para parear de novo.");}
    else choose(f,e instanceof StreamException?describe((StreamException)e):e instanceof LinkageError?NO_NATIVE:"Não foi possível abrir o streaming.");
   });}
  },"cyberdeck-stream-open").start();
 }
 /** Worker thread. Uses the authenticated SSH session once and closes it. */
 void pairStream(Favorites f,Ssh ssh,int token)throws Exception{
  runOnUiThread(()->{if(token==generation)status.setText("Pareando com a VM…");});
  java.security.cert.X509Certificate known=streams.pin(f.host);
  StreamHost host=connectHost(f,known,token);
  streams.save(f.host,StreamPairing.run(host,StreamPairing.deviceName(android.os.Build.MODEL),known,StreamPairing.over(ssh)));
 }
 StreamHost.Launch openStream(Favorites f,int token)throws Exception{
  runOnUiThread(()->{if(token==generation)status.setText("Abrindo a tela da VM…");});
  int[] size=shape(resolution(f.name));
  return connectHost(f,streams.pin(f.host),token).open(size[0],size[1],StreamView.FPS,StreamNative.launchQuery());
 }
 boolean wide(){return getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;}
 /** Desktop size that fills the screen area of the way the phone is held now. */
 int[] shape(int side){
  android.graphics.Point p=new android.graphics.Point();getWindowManager().getDefaultDisplay().getRealSize(p);int small=Math.min(p.x,p.y),large=Math.max(p.x,p.y);
  WindowInsets in=android.os.Build.VERSION.SDK_INT>=28?getWindow().getDecorView().getRootWindowInsets():null;DisplayCutout notch=in==null?null:in.getDisplayCutout();
  if(notch!=null)large-=notch.getSafeInsetTop()+notch.getSafeInsetBottom()+notch.getSafeInsetLeft()+notch.getSafeInsetRight();
  boolean w=openedWide=wide();
  return Resolution.shape(side,DesktopViewport.width(w?large:small,w,getResources().getDisplayMetrics().density),w?small:large,small);
 }
 volatile boolean openedWide;
 /** The host only takes a new size on a fresh launch. Programs stay open; the last picture stays until the new one. */
 void turned(){
  ++generation;stream.close();stream.status.setText("Ajustando a tela…");stream.status.setVisibility(View.VISIBLE);
  final StreamHost pending=streamHost;streamHost=null;if(pending!=null)new Thread(pending::close,"cyberdeck-stream-cancel").start();
  openDesktop(chosen);
 }
 @Override public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(stream!=null&&openedWide!=wide())turned();}
 private StreamHost connectHost(Favorites f,java.security.cert.X509Certificate pin,int token)throws Exception{
  StreamHost h=new StreamHost(f.host,StreamHost.HTTP,StreamHost.HTTPS,streams.identity(),pin);
  streamHost=h;if(token!=generation)h.close();return h;
 }
 void showStream(Favorites f,StreamHost.Launch launch){
  boolean first=stream==null;active=true;connecting=false;if(password!=null)password.setText("");
  stream=new StreamView(this,launch,reason->{disconnect();choose(f,describe(reason));});
  setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
  setContentView(stream);immersive();
  setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR); // the keyboard is only there sideways, so ignore the rotation lock
  if(openedWide!=wide()){turned();return;} // turned while connecting
  if(!first)return;
  if(!openedWide)Toast.makeText(this,"Vire o celular para usar o teclado.",Toast.LENGTH_SHORT).show();
  if(volume()==0)Toast.makeText(this,"O volume de mídia do celular está no zero.",Toast.LENGTH_LONG).show();
 }
 void immersive(){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);}
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused&&stream!=null)immersive();}
 String describe(StreamException e){return heading(e.kind)+". "+e.getMessage();}
 String heading(StreamException.Kind kind){
  switch(kind){
   case ROUTE:return "Sem conexão com o servidor de streaming";
   case PAIRING:return "Falha no pareamento";
   case IDENTITY:return "Conexão bloqueada. Confira a VM; se a mudança for esperada, use “Esquecer pareamento do streaming”";
   case CAPTURE:return "Sem vídeo da VM";
   case DECODER:return "Falha de vídeo no celular";
   case HOST:return "O servidor de streaming respondeu com erro";
   default:return "Falha no streaming";
  }
 }
 void saveFailed(){Toast.makeText(this,"Conectado, mas não foi possível salvar a senha.",Toast.LENGTH_LONG).show();}
 void confirmHost(Ssh.UntrustedHost candidate,int token){
  Favorites current=chosen;
  status.setText("Servidor novo. A senha ainda não foi enviada.");
  new AlertDialog.Builder(this).setTitle("Confiar neste servidor?")
   .setMessage(current.host+":"+current.port+"\n\nConfirme apenas se reconhecer o endereço e estiver em uma rede confiável. O Cyberdeck vai lembrar a identidade deste servidor.")
   .setPositiveButton("Confiar e conectar",(d,w)->{
    if(token!=generation||chosen!=current)return;
    String saved=favs().getString(current.name,"");
    if(!saved.equals(current.encode())){home();return;}
    Favorites trusted=current.withSshPin(candidate.fingerprint);
    if(!favs().edit().putString(trusted.name,trusted.encode()).commit()){status.setText("Não foi possível salvar a identidade do servidor.");return;}
    chosen=trusted;start();
   }).setNegativeButton("Cancelar",(d,w)->status.setText("Conexão cancelada.")).show();
 }
 void showSession(String h,View content){active=true;connecting=false;password.setText("");LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setBackgroundColor(Skin.tone(Skin.now.page,.04f));LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(14),0,dp(6),0);TextView title=text("SSH  //  "+h,15,Skin.now.mark);title.setSingleLine();bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));Button end=button("Sair");end.setOnClickListener(v->onBackPressed());bar.addView(end);page.addView(bar);page.addView(content,new LinearLayout.LayoutParams(-1,0,1));setContentView(page);}
 void migrateDesktopData(){
  SharedPreferences prefs=favs();SharedPreferences.Editor edit=prefs.edit();boolean changed=false;
  for(java.util.Map.Entry<String,?> entry:prefs.getAll().entrySet())if(entry.getValue() instanceof String){
   String old=(String)entry.getValue();try{String clean=Favorites.decode(old).encode();if(!clean.equals(old)){edit.putString(entry.getKey(),clean);changed=true;}}catch(IllegalArgumentException ignored){}
  }
  if(changed)edit.apply();passwords.clearLegacyDesktop();
 }
 SharedPreferences favs(){return getSharedPreferences("favorites-v1",MODE_PRIVATE);}
 void openFavorite(String name){try{choose(Favorites.decode(favs().getString(name,"")));}catch(IllegalArgumentException e){new AlertDialog.Builder(this).setMessage("Favorito inválido.").setPositiveButton("Excluir",(a,b)->{passwords.forget(name);favs().edit().remove(name).apply();home();}).setNegativeButton("Voltar",null).show();}}
 private void upright(){setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);}
 void disconnect(){++generation;
  if(stream!=null){stream.close();lastSound=stream.sound(volume());stream=null;upright();}
  final StreamHost pending=streamHost;streamHost=null;if(pending!=null)new Thread(pending::close,"cyberdeck-stream-cancel").start();
  if(session!=null){session.close();session=null;}}
 @Override public void onBackPressed(){if(active){new AlertDialog.Builder(this).setMessage("Encerrar esta conexão?").setNegativeButton("Continuar",null).setPositiveButton("Encerrar",(d,w)->{disconnect();home();}).show();}else if(!onHome){disconnect();home();}else super.onBackPressed();}
 @Override protected void onStop(){super.onStop();if(stream!=null||connecting&&toStream){disconnect();if(!isFinishing())choose(chosen,"O streaming foi encerrado porque o app saiu da tela.");}}
 @Override protected void onDestroy(){disconnect();super.onDestroy();}
}