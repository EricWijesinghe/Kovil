package com.kovil.integration.tosspayout.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class TossJweTest {

  private static final String KEY =
      "00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff";
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-07T00:00:00Z"), ZoneOffset.UTC);

  @Test
  void roundTripsAndProducesFiveCompactParts() {
    TossJwe jwe = new TossJwe(KEY, CLOCK);

    String token = jwe.encrypt("{\"payouts\":[]}");

    assertThat(token.split("\\.", -1)).hasSize(5);
    assertThat(token.split("\\.", -1)[1]).isEmpty();
    assertThat(TossJwe.isCompact(token)).isTrue();
    assertThat(jwe.decrypt(token)).isEqualTo("{\"payouts\":[]}");
  }

  @Test
  void tamperedCiphertextIsRejected() {
    TossJwe jwe = new TossJwe(KEY, CLOCK);
    String[] parts = jwe.encrypt("{\"a\":1}").split("\\.", -1);
    parts[3] =
        parts[3].substring(0, parts[3].length() - 2) + (parts[3].endsWith("AA") ? "BB" : "AA");

    assertThatThrownBy(() -> jwe.decrypt(String.join(".", parts)))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void keyMustBe32Bytes() {
    assertThatThrownBy(() -> new TossJwe("abcd", CLOCK)).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void plainJsonIsNotCompact() {
    assertThat(TossJwe.isCompact("{\"status\":\"COMPLETED\"}")).isFalse();
  }
}
