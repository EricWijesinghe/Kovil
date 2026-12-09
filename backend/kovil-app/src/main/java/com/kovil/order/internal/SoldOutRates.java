package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.SoldOutRate;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pure 30-day sold-out rate (S-23 notice). Percent has one decimal, half-up; zero without orders.
 */
final class SoldOutRates {

  static final int WINDOW_DAYS = 30;

  /**
   * shortcut: mirrors seller SellerPenaltyPolicy.SOLD_OUT_PERCENT_LIMIT, which the order module
   * cannot call.
   */
  static final int WARNING_PERCENT = 5;

  private static final int PERCENT = 100;

  private SoldOutRates() {}

  static SoldOutRate of(long soldOutCancels, long orders) {
    BigDecimal percent =
        orders <= 0
            ? BigDecimal.ZERO.setScale(1)
            : BigDecimal.valueOf(soldOutCancels * PERCENT)
                .divide(BigDecimal.valueOf(orders), 1, RoundingMode.HALF_UP);
    return new SoldOutRate(soldOutCancels, orders, percent, WARNING_PERCENT, WINDOW_DAYS);
  }
}
