package com.kovil.auth.internal;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.time.Instant;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** RFC 6238 TOTP: HMAC-SHA1, 6 digits, 30 s step, one step of clock drift either side. */
final class TotpVerifier {

  static final long STEP_SECONDS = 30L;
  static final int DRIFT_STEPS = 1;
  private static final int DYNAMIC_MASK = 0x7fff_ffff;
  private static final int BYTE_MASK = 0xff;
  private static final int OFFSET_MASK = 0x0f;
  private static final int MOD_OFFSET = 4;
  private static final long MODULUS = 1_000_000L;

  private TotpVerifier() {}

  /** Returns the matching time step, or -1 when the code matches none of the windows. */
  static long matchingStep(byte[] key, String code, Instant now) {
    long current = now.getEpochSecond() / STEP_SECONDS;
    long matched = -1L;
    for (long s = current - DRIFT_STEPS; s <= current + DRIFT_STEPS; s++) {
      if (code.equals(code(key, s))) {
        matched = s;
      }
    }
    return matched;
  }

  static String code(byte[] key, long step) {
    try {
      Mac mac = Mac.getInstance("HmacSHA1");
      mac.init(new SecretKeySpec(key, "HmacSHA1"));
      byte[] hash = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(step).array());
      int offset = hash[hash.length - 1] & OFFSET_MASK;
      int binary =
          ((hash[offset] & BYTE_MASK) << 24)
              | ((hash[offset + 1] & BYTE_MASK) << 16)
              | ((hash[offset + 2] & BYTE_MASK) << 8)
              | (hash[offset + MOD_OFFSET - 1] & BYTE_MASK);
      long otp = (binary & DYNAMIC_MASK) % MODULUS;
      return String.format("%06d", otp);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("HmacSHA1 unavailable", e);
    }
  }
}
