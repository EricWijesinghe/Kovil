package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ShipmentUndoWindowTest {

  private static final Instant SHIPPED = Instant.parse("2026-01-01T00:00:00Z");

  @Test
  void opensImmediatelyAfterShipping() {
    assertThat(ShipmentUndoWindow.isOpen(SHIPPED, SHIPPED)).isTrue();
  }

  @Test
  void stillOpenJustBeforeThirtyMinutes() {
    assertThat(ShipmentUndoWindow.isOpen(SHIPPED, SHIPPED.plusSeconds(29 * 60 + 59))).isTrue();
  }

  @Test
  void closesAtExactlyThirtyMinutes() {
    assertThat(ShipmentUndoWindow.isOpen(SHIPPED, SHIPPED.plus(ShipmentUndoWindow.WINDOW)))
        .isFalse();
  }

  @Test
  void closedWithoutShipment() {
    assertThat(ShipmentUndoWindow.isOpen(null, SHIPPED)).isFalse();
  }
}
