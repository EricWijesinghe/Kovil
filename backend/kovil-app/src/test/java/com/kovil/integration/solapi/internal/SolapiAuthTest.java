package com.kovil.integration.solapi.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SolapiAuthTest {

  @Test
  void hmacSha256MatchesRfc4231Vector() {
    // RFC 4231 test case 2: key "Jefe", data "what do ya want for nothing?"
    assertThat(SolapiAuth.hmacHex("Jefe", "what do ya want for nothing?"))
        .isEqualTo("5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843");
  }

  @Test
  void headerCarriesKeyDateSaltAndSignature() {
    String header = SolapiAuth.header("key", "secret", "2026-12-07T00:00:00Z", "salt");

    assertThat(header)
        .startsWith("HMAC-SHA256 apiKey=key, date=2026-12-07T00:00:00Z, salt=salt, signature=")
        .doesNotContain("secret");
  }

  @Test
  void smsUnder90BytesIsSmsElseLms() {
    assertThat(SolapiSmsGateway.type("짧은 문자")).isEqualTo("SMS");
    assertThat(SolapiSmsGateway.type("x".repeat(91))).isEqualTo("LMS");
  }
}
