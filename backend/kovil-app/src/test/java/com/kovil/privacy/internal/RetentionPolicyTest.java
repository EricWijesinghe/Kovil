package com.kovil.privacy.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class RetentionPolicyTest {

  @Test
  void purgeAfterCountsMonthsInSeoulTime() {
    Instant deletedAt = Instant.parse("2026-12-08T00:00:00Z");

    Instant purgeAfter = RetentionPolicy.purgeAfter(deletedAt, 60);

    assertThat(purgeAfter).isEqualTo(Instant.parse("2031-12-08T00:00:00Z"));
  }

  @Test
  void purgeAfterClampsToLastDayOfShortMonth() {
    Instant deletedAt = Instant.parse("2026-01-31T00:00:00Z");

    Instant purgeAfter = RetentionPolicy.purgeAfter(deletedAt, 1);

    assertThat(purgeAfter).isEqualTo(Instant.parse("2026-02-28T00:00:00Z"));
  }
}
