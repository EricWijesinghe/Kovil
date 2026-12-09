package com.kovil.order.internal;

import com.kovil.order.internal.OrderRows.OrderRow;

/**
 * Resume re-check rule: an unpaid order is charged only at the amount the buyer was shown. Points
 * are fixed at checkout, so the points the order already spent are recovered from its stored totals
 * (shipping is re-priced with the cart).
 */
final class ResumeRecheck {

  private ResumeRecheck() {}

  static boolean amountUnchanged(
      OrderRow order, long itemsNow, long discountNow, long shippingNow) {
    long pointsSpent =
        order.itemsKrw() - order.discountKrw() + order.shippingKrw() - order.totalKrw();
    return itemsNow - discountNow + shippingNow - pointsSpent == order.totalKrw();
  }
}
