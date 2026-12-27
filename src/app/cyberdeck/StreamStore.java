package app.cyberdeck;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.Base64;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/** Streaming identity (private key wrapped by its own Android Keystore key) and the certificate pinned for each host. */
final class StreamStore {
 private static final String ALIAS="app.cyberdeck.streaming.aes.v1";
 private final SharedPreferences store;
 StreamStore(Context c){store=c.getSharedPreferences("streaming-v1",Context.MODE_PRIVATE);}
 private static SecretKey key(boolean create)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
  if(!create)throw new GeneralSecurityException("Chave indisponível");
  KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setKeySize(256)
   .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());
  return g.generateKey();
 }
 /** Slow the first time (RSA generation): call off the main thread. An unreadable identity is replaced and must pair again. */
 synchronized StreamIdentity identity()throws Exception{
  String cert=store.getString("client.cert",null),sealed=store.getString("client.key",null);
  if(cert!=null&&sealed!=null)try{
   byte[] der=Base64.getDecoder().decode(cert);
   return StreamIdentity.restore(der,Base64.getDecoder().decode(SecretBox.openStreamKey(key(false),der,sealed)));
  }catch(GeneralSecurityException|IllegalArgumentException unreadable){/* regenerate below */}
  StreamIdentity id=StreamIdentity.generate();byte[] der=id.certificate.getEncoded();
  String box=SecretBox.sealStreamKey(key(true),der,Base64.getEncoder().encodeToString(id.key.getEncoded()));
  if(!store.edit().putString("client.cert",Base64.getEncoder().encodeToString(der)).putString("client.key",box).commit())throw new GeneralSecurityException("Falha ao gravar a identidade do streaming");
  return id;
 }
 private static String slot(String host){return "server:"+host.toLowerCase(java.util.Locale.ROOT);}
 /** Null when never paired. A damaged entry must not silently become "first contact", so it throws. */
 X509Certificate pin(String host){
  String v=store.getString(slot(host),null);if(v==null)return null;
  try{return StreamIdentity.parse(Base64.getDecoder().decode(v));}catch(GeneralSecurityException|IllegalArgumentException e){throw new IllegalStateException("Pareamento salvo ilegível",e);}
 }
 boolean paired(String host){return store.contains(slot(host));}
 void save(String host,X509Certificate c)throws GeneralSecurityException{
  if(!store.edit().putString(slot(host),Base64.getEncoder().encodeToString(c.getEncoded())).commit())throw new GeneralSecurityException("Falha ao gravar o pareamento");
 }
 void forget(String host){store.edit().remove(slot(host)).apply();}
}
