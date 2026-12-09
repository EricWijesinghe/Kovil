package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.internal.OrderRows.OrderRow;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ResumeRecheckTest {

  private static final long ITEMS = 100_000L;
  private static final long DISCOUNT = 10_000L;
  private static final long SHIPPING = 3_000L;
  private static final long POINTS = 5_000L;
  private static final long TOTAL = ITEMS - DISCOUNT + SHIPPING - POINTS;

  @Test
  void unchangedWhenItemsAndDiscountMatchTheStoredOrder() {
    assertThat(ResumeRecheck.amountUnchanged(order(), ITEMS, DISCOUNT, SHIPPING)).isTrue();
  }

  @Test
  void changedWhenAnItemPriceMovedUp() {
    assertThat(ResumeRecheck.amountUnchanged(order(), ITEMS + 1_000L, DISCOUNT, SHIPPING))
        .isFalse();
  }

  @Test
  void changedWhenACouponNoLongerDiscountsTheSameAmount() {
    assertThat(ResumeRecheck.amountUnchanged(order(), ITEMS, 0L, SHIPPING)).isFalse();
  }

  @Test
  void changedWhenASellerShippingFeeAppears() {
    // A seller crossed or lost its free-shipping threshold: the fee the buyer was shown changed.
    assertThat(ResumeRecheck.amountUnchanged(order(), ITEMS, DISCOUNT, 0L)).isFalse();
  }

  @Test
  void pointsSpentAtCheckoutAreNotCountedAsAChange() {
    // Same items and discount with the points already spent: the stored total still matches.
    assertThat(ResumeRecheck.amountUnchanged(order(), ITEMS, DISCOUNT, SHIPPING)).isTrue();
  }

  private static OrderRow order() {
    return new OrderRow(
        UUID.randomUUID(),
        "20261208-0001",
        1L,
        OrderState.PENDING_PAYMENT,
        ITEMS,
        DISCOUNT,
        SHIPPING,
        TOTAL,
        Instant.EPOCH,
        Instant.EPOCH,
        null);
  }
}
