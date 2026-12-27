package app.cyberdeck;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class SecretBox {
 private static final int IV_BYTES=12;
 private static byte[] context(Favorites f){
  StringBuilder b=new StringBuilder("Cyberdeck:v1:SSH");
  for(String s:new String[]{f.name,f.host,f.port,f.user,f.pin,""})b.append(':').append(s.length()).append(':').append(s);
  return b.toString().getBytes(StandardCharsets.UTF_8);
 }
 static String seal(SecretKey key,Favorites f,String value)throws GeneralSecurityException{return seal(key,context(f),value);}
 /** Streaming client key: bound to its certificate, never interchangeable with an SSH password. */
 static String sealStreamKey(SecretKey key,byte[] certificate,String value)throws GeneralSecurityException{return seal(key,streamContext(certificate),value);}
 static String openStreamKey(SecretKey key,byte[] certificate,String value)throws GeneralSecurityException{return open(key,streamContext(certificate),value);}
 private static byte[] streamContext(byte[] certificate)throws GeneralSecurityException{
  return ("Cyberdeck:v1:STREAM:"+Base64.getEncoder().encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(certificate))).getBytes(StandardCharsets.UTF_8);
 }
 private static String seal(SecretKey key,byte[] aad,String value)throws GeneralSecurityException{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key);c.updateAAD(aad);
  byte[] iv=c.getIV();if(iv.length!=IV_BYTES)throw new GeneralSecurityException("IV inválido");
  byte[] clear=value.getBytes(StandardCharsets.UTF_8);byte[] encrypted;
  try{encrypted=c.doFinal(clear);}finally{Arrays.fill(clear,(byte)0);}
  byte[] envelope=Arrays.copyOf(iv,iv.length+encrypted.length);System.arraycopy(encrypted,0,envelope,iv.length,encrypted.length);
  return Base64.getEncoder().encodeToString(envelope);
 }
 static String open(SecretKey key,Favorites f,String value)throws GeneralSecurityException{return open(key,context(f),value);}
 private static String open(SecretKey key,byte[] aad,String value)throws GeneralSecurityException{
  byte[] data;try{data=Base64.getDecoder().decode(value);}catch(IllegalArgumentException e){throw new GeneralSecurityException("Credencial inválida",e);}
  if(data.length<IV_BYTES+16)throw new GeneralSecurityException("Credencial incompleta");
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,data,0,IV_BYTES));c.updateAAD(aad);
  byte[] clear=c.doFinal(data,IV_BYTES,data.length-IV_BYTES);
  try{return new String(clear,StandardCharsets.UTF_8);}finally{Arrays.fill(clear,(byte)0);}
 }
}
