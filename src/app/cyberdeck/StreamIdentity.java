package app.cyberdeck;

import java.io.ByteArrayInputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;
import org.bouncycastle.asn1.*;
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.*;

/** Self-signed RSA client identity used by GameStream. JCA does the crypto; Bouncy Castle only encodes X.509. */
final class StreamIdentity {
 final X509Certificate certificate;
 final PrivateKey key;
 private StreamIdentity(X509Certificate certificate,PrivateKey key){this.certificate=certificate;this.key=key;}

 static StreamIdentity generate()throws GeneralSecurityException{
  KeyPairGenerator g=KeyPairGenerator.getInstance("RSA");g.initialize(2048);KeyPair pair=g.generateKeyPair();
  AlgorithmIdentifier algorithm=new AlgorithmIdentifier(PKCSObjectIdentifiers.sha256WithRSAEncryption,DERNull.INSTANCE);
  X500Name name=new X500Name("CN=Cyberdeck");
  long now=System.currentTimeMillis(),day=86400000L;
  V3TBSCertificateGenerator t=new V3TBSCertificateGenerator();
  t.setSerialNumber(new ASN1Integer(new BigInteger(63,new SecureRandom()).setBit(0)));
  t.setIssuer(name);t.setSubject(name);t.setSignature(algorithm);
  t.setStartDate(new Time(new Date(now-day),Locale.ENGLISH));t.setEndDate(new Time(new Date(now+20*365*day),Locale.ENGLISH));
  t.setSubjectPublicKeyInfo(SubjectPublicKeyInfo.getInstance(pair.getPublic().getEncoded()));
  try{
   TBSCertificate body=t.generateTBSCertificate();
   Signature s=Signature.getInstance("SHA256withRSA");s.initSign(pair.getPrivate());s.update(body.getEncoded(ASN1Encoding.DER));
   ASN1EncodableVector v=new ASN1EncodableVector();v.add(body);v.add(algorithm);v.add(new DERBitString(s.sign()));
   return new StreamIdentity(parse(new DERSequence(v).getEncoded(ASN1Encoding.DER)),pair.getPrivate());
  }catch(java.io.IOException e){throw new GeneralSecurityException(e);}
 }
 static StreamIdentity restore(byte[] certificate,byte[] pkcs8)throws GeneralSecurityException{
  X509Certificate c=parse(certificate);PrivateKey k=KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
  byte[] probe=new byte[32];new SecureRandom().nextBytes(probe);
  if(!verify(c,probe,sign(k,probe)))throw new GeneralSecurityException("Chave e certificado não correspondem");
  return new StreamIdentity(c,k);
 }
 static X509Certificate parse(byte[] derOrPem)throws GeneralSecurityException{
  return (X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(derOrPem));
 }
 static byte[] sign(PrivateKey key,byte[] data)throws GeneralSecurityException{Signature s=Signature.getInstance("SHA256withRSA");s.initSign(key);s.update(data);return s.sign();}
 static boolean verify(X509Certificate c,byte[] data,byte[] signature)throws GeneralSecurityException{
  String algorithm="EC".equals(c.getPublicKey().getAlgorithm())?"SHA256withECDSA":"SHA256withRSA";
  Signature s=Signature.getInstance(algorithm);s.initVerify(c.getPublicKey());s.update(data);
  try{return s.verify(signature);}catch(SignatureException malformed){return false;}
 }
 /** OpenSSL-style PEM with Unix line endings: Sunshine stores and compares this text. */
 byte[] pem(){
  try{return ("-----BEGIN CERTIFICATE-----\n"+Base64.getMimeEncoder(64,new byte[]{'\n'}).encodeToString(certificate.getEncoded())+"\n-----END CERTIFICATE-----\n").getBytes(StandardCharsets.US_ASCII);}
  catch(java.security.cert.CertificateEncodingException e){throw new IllegalStateException(e);}
 }
}
