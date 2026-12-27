package app.cyberdeck;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.KeyStore;
import java.security.GeneralSecurityException;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

final class SavedPasswords {
 private static final String ALIAS="app.cyberdeck.credentials.aes.v1";
 private final SharedPreferences store;
 SavedPasswords(Context c){store=c.getSharedPreferences("encrypted-passwords-v1",Context.MODE_PRIVATE);}
 private static synchronized SecretKey key(boolean create)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
  if(!create)throw new GeneralSecurityException("Chave indisponível");
  KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
    .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
    .setRandomizedEncryptionRequired(true).build());
  return gen.generateKey();
 }
 private String slot(String name){return "ssh:"+name;}
 boolean hasSsh(String name){return store.contains(slot(name));}
 boolean has(String name){return hasSsh(name);}
 String get(Favorites f)throws Exception{String data=store.getString(slot(f.name),null);return data==null?"":SecretBox.open(key(false),f,data);}
 void save(Favorites f,String value)throws Exception{
  if(f.pin.isEmpty()||value.isEmpty())return;
  if(!store.edit().putString(slot(f.name),SecretBox.seal(key(true),f,value)).commit())throw new GeneralSecurityException("Falha ao gravar credencial");
 }
 void forgetSsh(String name){store.edit().remove(slot(name)).apply();}
 void forget(String name){forgetSsh(name);}
 void clearLegacyDesktop(){
  SharedPreferences.Editor e=store.edit();boolean changed=false;
  for(String k:store.getAll().keySet())if(k.startsWith("vnc:")||k.startsWith("rdp:")){e.remove(k);changed=true;}
  if(changed)e.apply();
 }
}
