package com.kovil.telecom.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PartnerSignerTest {

  private static final String FIXTURE = "fixture-partner-signing-material-0";
  private static final byte[] BODY = "{\"eventId\":\"e1\"}".getBytes(StandardCharsets.UTF_8);
  private static final long NOW = 1_800_000_000L;

  @Test
  void acceptsSignatureMadeWithinTolerance() {
    String sig = PartnerSigner.sign(FIXTURE, NOW, BODY);
    assertThat(PartnerSigner.verify(FIXTURE, String.valueOf(NOW), sig, BODY, NOW + 300)).isTrue();
  }

  @Test
  void rejectsTamperedBodyWrongSecretAndStaleTimestamp() {
    String sig = PartnerSigner.sign(FIXTURE, NOW, BODY);
    byte[] tampered = "{\"eventId\":\"e2\"}".getBytes(StandardCharsets.UTF_8);
    assertThat(PartnerSigner.verify(FIXTURE, String.valueOf(NOW), sig, tampered, NOW)).isFalse();
    assertThat(
            PartnerSigner.verify(
                "another-secret-value-xxxxxxxxxxxxxx", String.valueOf(NOW), sig, BODY, NOW))
        .isFalse();
    assertThat(PartnerSigner.verify(FIXTURE, String.valueOf(NOW), sig, BODY, NOW + 301)).isFalse();
  }

  @Test
  void rejectsMissingOrMalformedHeaders() {
    String sig = PartnerSigner.sign(FIXTURE, NOW, BODY);
    assertThat(PartnerSigner.verify(FIXTURE, null, sig, BODY, NOW)).isFalse();
    assertThat(PartnerSigner.verify(FIXTURE, "not-a-number", sig, BODY, NOW)).isFalse();
    assertThat(PartnerSigner.verify(FIXTURE, String.valueOf(NOW), null, BODY, NOW)).isFalse();
  }
}
