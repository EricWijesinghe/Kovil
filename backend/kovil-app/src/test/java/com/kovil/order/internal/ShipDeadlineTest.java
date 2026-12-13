package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ShipDeadlineTest {

  /** Monday 10:00 KST. */
  private static final Instant PAID = Instant.parse("2027-03-01T01:00:00Z");

  @Test
  void groupsAwaitingTrackingCarryTheDispatchDeadline() {
    Instant due = TrackingAnomaly.dispatchDeadline(PAID);

    assertThat(ShipDeadline.dueAt(OrderState.PAID, PAID)).isEqualTo(due);
    assertThat(ShipDeadline.dueAt(OrderState.PREPARING, PAID)).isEqualTo(due);
  }

  @Test
  void shippedOrUnpaidGroupsHaveNoDeadline() {
    assertThat(ShipDeadline.dueAt(OrderState.SHIPPED, PAID)).isNull();
    assertThat(ShipDeadline.dueAt(OrderState.PAID, null)).isNull();
  }
}
