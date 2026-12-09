package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class DispatchDeadlineTest {

  @Test
  void twoBusinessDaysAfterPaymentOnAWeekday() {
    // Tue 2026-12-08 10:00 KST -> Thu 2026-12-10 10:00 KST
    Instant paid = Instant.parse("2026-12-08T01:00:00Z");
    assertThat(DispatchDeadline.dueAt(paid)).isEqualTo(Instant.parse("2026-12-10T01:00:00Z"));
  }

  @Test
  void weekendDoesNotCount() {
    // Fri 2026-12-11 10:00 KST -> Tue 2026-12-15 10:00 KST (Sat and Sun skipped)
    Instant paid = Instant.parse("2026-12-11T01:00:00Z");
    assertThat(DispatchDeadline.dueAt(paid)).isEqualTo(Instant.parse("2026-12-15T01:00:00Z"));
  }

  @Test
  void unpaidHasNoDeadline() {
    assertThat(DispatchDeadline.dueAt(null)).isNull();
  }
}
