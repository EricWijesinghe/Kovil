import java.math.BigInteger;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;

/** Prints fake, per-run env lines for the image smoke: two 32-byte keys and an ES256 JWK. */
public class GenKeys {

  private static String key32() {
    byte[] key = new byte[32];
    new SecureRandom().nextBytes(key);
    return Base64.getEncoder().encodeToString(key);
  }

  private static String enc(BigInteger v) {
    byte[] b = v.toByteArray();
    int from = b.length > 32 ? b.length - 32 : 0;
    byte[] out = new byte[32];
    System.arraycopy(b, from, out, 32 - (b.length - from), b.length - from);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(out);
  }

  public static void main(String[] args) throws Exception {
    var kp = KeyPairGenerator.getInstance("EC");
    kp.initialize(new ECGenParameterSpec("secp256r1"));
    var pair = kp.generateKeyPair();
    var pub = (ECPublicKey) pair.getPublic();
    var priv = (ECPrivateKey) pair.getPrivate();
    System.out.println("KOVIL_DATA_KEY=" + key32());
    System.out.println("KOVIL_BLIND_INDEX_KEY=" + key32());
    System.out.printf(
        "KOVIL_JWT_JWK={\"kty\":\"EC\",\"crv\":\"P-256\",\"kid\":\"smoke-1\",\"x\":\"%s\",\"y\":\"%s\",\"d\":\"%s\"}%n",
        enc(pub.getW().getAffineX()), enc(pub.getW().getAffineY()), enc(priv.getS()));
  }
}
