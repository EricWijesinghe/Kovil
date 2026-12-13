package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ProductReviewWindowTest {

  private static final Instant FROM = Instant.parse("2026-12-09T15:00:00Z");

  @Test
  void registeredWindowCountsSubmissionsInTheDay() {
    String sql = ProductRepository.windowStatus(FROM, false);
    assertThat(sql)
        .contains("p.submitted_at >= :from", "p.status IN ('PENDING_REVIEW', 'LIVE', 'PAUSED')");
    assertThat(sql).doesNotContain("p.updated_at");
  }

  @Test
  void editedWindowCountsLiveEditsOfEarlierSubmissions() {
    String sql = ProductRepository.windowStatus(FROM, true);
    assertThat(sql)
        .contains(
            "p.updated_at >= :from", "p.submitted_at < :from", "p.status IN ('LIVE', 'PAUSED')");
    assertThat(sql).doesNotContain("PENDING_REVIEW");
  }

  @Test
  void noDayMeansThePendingQueue() {
    assertThat(ProductRepository.windowStatus(null, false))
        .isEqualTo("p.status = 'PENDING_REVIEW'");
  }
}
