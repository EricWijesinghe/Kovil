package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CouponCodesTest {

  @Test
  void normalizeTrimsAndUppercases() {
    assertThat(CouponCodes.normalize("  summer-25 ")).isEqualTo("SUMMER-25");
  }

  @Test
  void rejectsShortAndSymbolCodes() {
    assertThat(CouponCodes.isValid("AB")).isFalse();
    assertThat(CouponCodes.isValid("BAD CODE")).isFalse();
    assertThat(CouponCodes.isValid("SUMMER25")).isTrue();
  }

  @Test
  void hashIsStableSha256Hex() {
    assertThat(CouponCodes.hash("ABCD"))
        .hasSize(64)
        .isEqualTo(CouponCodes.hash("ABCD"))
        .isNotEqualTo(CouponCodes.hash("ABCE"));
  }

  @Test
  void generatedCodesAreValidAndDistinct() {
    String a = CouponCodes.generate();
    String b = CouponCodes.generate();

    assertThat(CouponCodes.isValid(a)).isTrue();
    assertThat(a).hasSize(10).isNotEqualTo(b);
  }
}
