package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;

class CatalogNewBadgeTest {

  @Test
  void newBadgeCoversTheLast30Days() {
    assertThat(CatalogQueryRepository.isNew(Instant.now().minus(1, ChronoUnit.DAYS))).isTrue();
    assertThat(CatalogQueryRepository.isNew(Instant.now().minus(31, ChronoUnit.DAYS))).isFalse();
  }

  @Test
  void bestBadgeIsOffUntilSalesRankingExists() {
    assertThat(CatalogQueryRepository.isBest(java.util.UUID.randomUUID())).isFalse();
  }
}
