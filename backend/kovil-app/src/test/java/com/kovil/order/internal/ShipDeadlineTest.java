package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ShipDeadlineTest {

  private static final Instant PAID_AT = Instant.parse("2026-12-07T00:00:00Z");
  private static final Instant DUE = Instant.parse("2026-12-09T00:00:00Z");

  @Test
  void dueTwoDaysAfterPaymentWhileAwaitingShipment() {
    assertThat(ShipDeadline.dueAt(OrderState.PAID, PAID_AT)).isEqualTo(DUE);
    assertThat(ShipDeadline.dueAt(OrderState.PREPARING, PAID_AT)).isEqualTo(DUE);
  }

  @Test
  void noDeadlineOnceShippedOrUnpaid() {
    assertThat(ShipDeadline.dueAt(OrderState.SHIPPED, PAID_AT)).isNull();
    assertThat(ShipDeadline.dueAt(OrderState.PAID, null)).isNull();
  }

  @Test
  void noAlertBeforeOneDayOut() {
    assertThat(ShipDeadline.kindAt(DUE, DUE.minusSeconds(86_401))).isNull();
  }

  @Test
  void warningFromOneDayBeforeUntilDue() {
    assertThat(ShipDeadline.kindAt(DUE, DUE.minusSeconds(86_400)))
        .isEqualTo(ShipDeadline.Kind.WARNING);
    assertThat(ShipDeadline.kindAt(DUE, DUE.minusSeconds(1))).isEqualTo(ShipDeadline.Kind.WARNING);
  }

  @Test
  void overdueAtAndAfterDue() {
    assertThat(ShipDeadline.kindAt(DUE, DUE)).isEqualTo(ShipDeadline.Kind.OVERDUE);
    assertThat(ShipDeadline.kindAt(DUE, DUE.plusSeconds(3600)))
        .isEqualTo(ShipDeadline.Kind.OVERDUE);
  }
}
