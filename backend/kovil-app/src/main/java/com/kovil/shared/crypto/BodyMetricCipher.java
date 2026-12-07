package com.kovil.shared.crypto;

import org.springframework.stereotype.Component;

/**
 * Body metrics (cm, kg) sealed with {@link FieldCipher}; coarse bands stay queryable. Null stays
 * null.
 */
@Component
public final class BodyMetricCipher {

  /** Width of one similar-buyer band, in cm or kg. */
  public static final int BAND_WIDTH = 5;

  private final FieldCipher cipher;

  public BodyMetricCipher(FieldCipher cipher) {
    this.cipher = cipher;
  }

  public byte[] seal(Integer metric) {
    return metric == null ? null : cipher.encrypt(String.valueOf(metric));
  }

  public Integer open(byte[] sealed) {
    return sealed == null ? null : Integer.valueOf(cipher.decrypt(sealed));
  }

  /**
   * Band index for a metric; metrics in the same band are indistinguishable to similar-buyer stats.
   */
  public static Integer band(Integer metric) {
    return metric == null ? null : metric / BAND_WIDTH;
  }
}
