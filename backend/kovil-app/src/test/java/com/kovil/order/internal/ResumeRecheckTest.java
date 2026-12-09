package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.internal.OrderRows.OrderRow;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ResumeRecheckTest {

  private static final long ITEMS = 100_000L;
  private static final long DISCOUNT = 10_000L;
  private static final long POINTS = 5_000L;
  private static final long SHIPPING = 3_000L;
  private static final long TOTAL = ITEMS - DISCOUNT - POINTS;

  @Test
  void unchangedWhenItemsAndDiscountMatchTheStoredOrder() {
    assertThat(ResumeRecheck.amountUnchanged(order(), ITEMS, DISCOUNT, 0L)).isTrue();
  }

  @Test
  void changedWhenAnItemPriceMovedUp() {
    assertThat(ResumeRecheck.amountUnchanged(order(), ITEMS + 1_000L, DISCOUNT, 0L)).isFalse();
  }

  @Test
  void changedWhenACouponNoLongerDiscountsTheSameAmount() {
    assertThat(ResumeRecheck.amountUnchanged(order(), ITEMS, 0L, 0L)).isFalse();
  }

  @Test
  void pointsSpentAtCheckoutAreNotCountedAsAChange() {
    // Same items and discount with the points already spent: the stored total still matches.
    assertThat(ResumeRecheck.amountUnchanged(order(), ITEMS, DISCOUNT, 0L)).isTrue();
  }

  @Test
  void changedWhenTheShippingFeeNowDiffersFromTheStoredOrder() {
    assertThat(ResumeRecheck.amountUnchanged(order(), ITEMS, DISCOUNT, SHIPPING)).isFalse();
  }

  @Test
  void unchangedWhenShippingIsStillChargedAsStored() {
    assertThat(ResumeRecheck.amountUnchanged(shippedOrder(), ITEMS, DISCOUNT, SHIPPING)).isTrue();
  }

  private static OrderRow shippedOrder() {
    return new OrderRow(
        UUID.randomUUID(),
        "20261208-0002",
        1L,
        OrderState.PENDING_PAYMENT,
        ITEMS,
        DISCOUNT,
        SHIPPING,
        TOTAL + SHIPPING,
        Instant.EPOCH,
        Instant.EPOCH,
        null);
  }

  private static OrderRow order() {
    return new OrderRow(
        UUID.randomUUID(),
        "20261208-0001",
        1L,
        OrderState.PENDING_PAYMENT,
        ITEMS,
        DISCOUNT,
        0L,
        TOTAL,
        Instant.EPOCH,
        Instant.EPOCH,
        null);
  }
}
