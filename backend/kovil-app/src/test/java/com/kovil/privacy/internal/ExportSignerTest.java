package com.kovil.privacy.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ExportSignerTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final UUID ID = UUID.fromString("0190a1b2-c3d4-7e5f-8a6b-7c8d9e0f1a2b");

  @Test
  void validSignatureBeforeExpiryVerifies() {
    ExportSigner signer = signer("k3y", NOW);
    Instant exp = NOW.plusSeconds(900);

    String sig = signer.sign(ID, exp);

    assertThat(signer.verify(ID, exp.getEpochSecond(), sig)).isTrue();
  }

  @Test
  void tamperedIdOrExpiryOrSignatureFails() {
    ExportSigner signer = signer("k3y", NOW);
    Instant exp = NOW.plusSeconds(900);
    String sig = signer.sign(ID, exp);

    assertThat(signer.verify(UUID.randomUUID(), exp.getEpochSecond(), sig)).isFalse();
    assertThat(signer.verify(ID, exp.getEpochSecond() + 1, sig)).isFalse();
    assertThat(signer.verify(ID, exp.getEpochSecond(), "not-hex!")).isFalse();
  }

  @Test
  void expiredLinkFails() {
    ExportSigner signer = signer("k3y", NOW.plusSeconds(901));
    Instant exp = NOW.plusSeconds(900);
    String sig = signer("k3y", NOW).sign(ID, exp);

    assertThat(signer.verify(ID, exp.getEpochSecond(), sig)).isFalse();
  }

  @Test
  void missingKeyFailsClosed() {
    ExportSigner signer = signer("", NOW);

    assertThat(signer.verify(ID, NOW.getEpochSecond() + 60, "00")).isFalse();
    assertThatThrownBy(() -> signer.sign(ID, NOW.plusSeconds(60)))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("disabled");
  }

  private static ExportSigner signer(String key, Instant at) {
    return new ExportSigner(key, Clock.fixed(at, ZoneOffset.UTC));
  }
}
