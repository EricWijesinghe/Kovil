package com.kovil.auth.internal;

import com.webauthn4j.converter.util.ObjectConverter;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SplittableRandom;

/** Software ES256 authenticator that emits spec-shaped "none" attestations and assertions. */
@SuppressWarnings("deprecation")
final class SoftAuthenticator {

  static final String RP_ID = "api.test";
  static final String ORIGIN = "https://api.test";
  private static final byte FLAG_UP_UV = 0x05;
  private static final byte FLAG_AT_UP_UV = 0x45;

  private final KeyPair keyPair;
  private final byte[] credentialId = new byte[32];
  private final ObjectConverter converter = new ObjectConverter();

  SoftAuthenticator() throws Exception {
    KeyPairGenerator gen = KeyPairGenerator.getInstance("EC");
    gen.initialize(new ECGenParameterSpec("secp256r1"));
    this.keyPair = gen.generateKeyPair();
    new SplittableRandom().nextBytes(credentialId);
  }

  byte[] credentialId() {
    return credentialId.clone();
  }

  byte[] clientData(String type, byte[] challenge, String origin) {
    String json =
        "{\"type\":\""
            + type
            + "\",\"challenge\":\""
            + PasskeyCeremony.encode(challenge)
            + "\",\"origin\":\""
            + origin
            + "\",\"crossOrigin\":false}";
    return json.getBytes(StandardCharsets.UTF_8);
  }

  /** Attestation object with fmt "none" carrying the credential's COSE public key. */
  byte[] attestationObject(long counter) throws Exception {
    byte[] attested = attestedCredentialData();
    byte[] authData = concat(rpIdHash(), new byte[] {FLAG_AT_UP_UV}, u32(counter), attested);
    Map<String, Object> att = new LinkedHashMap<>();
    att.put("fmt", "none");
    att.put("attStmt", Map.of());
    att.put("authData", authData);
    return converter.getCborConverter().writeValueAsBytes(att);
  }

  /** authenticatorData for an assertion, followed by a signature over it and the client data. */
  Assertion assertion(byte[] clientData, long counter) throws Exception {
    byte[] authData = concat(rpIdHash(), new byte[] {FLAG_UP_UV}, u32(counter));
    return new Assertion(authData, sign(authData, clientData));
  }

  record Assertion(byte[] authenticatorData, byte[] signature) {}

  private byte[] attestedCredentialData() throws Exception {
    ECPublicKey pub = (ECPublicKey) keyPair.getPublic();
    Map<Integer, Object> cose = new LinkedHashMap<>();
    cose.put(1, 2);
    cose.put(3, -7);
    cose.put(-1, 1);
    cose.put(-2, unsigned32(pub.getW().getAffineX()));
    cose.put(-3, unsigned32(pub.getW().getAffineY()));
    byte[] coseBytes = converter.getCborConverter().writeValueAsBytes(cose);
    ByteBuffer buf = ByteBuffer.allocate(16 + 2 + credentialId.length + coseBytes.length);
    buf.put(new byte[16]).putShort((short) credentialId.length).put(credentialId).put(coseBytes);
    return buf.array();
  }

  private byte[] sign(byte[] authData, byte[] clientData) throws Exception {
    Signature sig = Signature.getInstance("SHA256withECDSA");
    sig.initSign(keyPair.getPrivate());
    sig.update(authData);
    sig.update(MessageDigest.getInstance("SHA-256").digest(clientData));
    return sig.sign();
  }

  private static byte[] rpIdHash() throws Exception {
    return MessageDigest.getInstance("SHA-256").digest(RP_ID.getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] u32(long value) {
    return ByteBuffer.allocate(4).putInt((int) value).array();
  }

  private static byte[] unsigned32(BigInteger value) {
    byte[] raw = value.toByteArray();
    byte[] out = new byte[32];
    int len = Math.min(raw.length, 32);
    System.arraycopy(raw, raw.length - len, out, 32 - len, len);
    return out;
  }

  private static byte[] concat(byte[]... parts) {
    int total = 0;
    for (byte[] p : parts) {
      total += p.length;
    }
    ByteBuffer buf = ByteBuffer.allocate(total);
    for (byte[] p : parts) {
      buf.put(p);
    }
    return buf.array();
  }
}
