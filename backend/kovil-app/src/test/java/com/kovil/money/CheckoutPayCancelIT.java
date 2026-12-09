package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.api.OrderDtos.CheckoutOrder;
import com.kovil.order.internal.CheckoutService;
import com.kovil.order.internal.OrderService;
import com.kovil.payment.api.PaymentDtos.ConfirmRequest;
import com.kovil.payment.internal.PaymentConfirmService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Checkout with coupon, points and time deal, paid, then cancelled before shipment. */
class CheckoutPayCancelIT extends MoneyFlowSupport {

  @Autowired private CheckoutService checkout;
  @Autowired private PaymentConfirmService payments;
  @Autowired private OrderService orders;

  @Test
  void cancelAfterPaymentRefundsRemainderAndRestoresCouponPointsAndDeal() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, 30_000, 10);
    timeDeal(sku, 20_000, 5);
    setCart(buyer, sku, 2); // 2 x 20,000 deal price
    UUID coupon = platformCoupon(buyer, 5_000);
    grantPoints(buyer, 3_000);

    // 40,000 deal items are under the free-shipping threshold, so 3,000 shipping is charged.
    CheckoutOrder order = checkout.create(buyer, UUID.randomUUID(), List.of(coupon), 2_000);
    UUID orderId = order.orderId();
    assertThat(order.amountKrw()).isEqualTo(36_000L);
    assertThat(pointsBalance(buyer)).isEqualTo(1_000L);

    payments.confirm(buyer, new ConfirmRequest("pk_money_cancel_1", orderId, 36_000L));
    await("order PAID", () -> "PAID".equals(orderStatus(orderId)));
    assertThat(captured(orderId)).isEqualTo(36_000L);

    orders.cancel(buyer, orderId, null);

    assertThat(orderStatus(orderId)).isEqualTo("CANCELLED");
    assertThat(tossCancels())
        .singleElement()
        .satisfies(c -> assertThat(c.amountKrw()).isEqualTo(captured(orderId)));
    assertThat(refunded(orderId)).isEqualTo(captured(orderId));

    assertThat(unbalancedJournals()).isZero();
    assertThat(ledgerTotal()).isZero();
    assertThat(payableBalance(seller)).isZero();

    assertThat(pointsBalance(buyer)).isEqualTo(3_000L);
    assertThat(redemptionState(coupon)).isEqualTo("RELEASED");
    assertThat(couponRedeemedCount(coupon)).isZero();
    assertThat(dealCounts(sku)).containsExactly(0L, 0L);
    assertThat(stockOnHandAndReserved(sku)).containsExactly(10L, 0L);
  }

  private String redemptionState(UUID coupon) {
    return jdbc.sql("SELECT state FROM promo_redemption WHERE coupon_id = :c")
        .param("c", coupon)
        .query(String.class)
        .single();
  }

  private long couponRedeemedCount(UUID coupon) {
    return jdbc.sql("SELECT redeemed_count FROM promo_coupon WHERE id = :c")
        .param("c", coupon)
        .query(Long.class)
        .single();
  }

  /** reserved_qty, sold_qty of the deal item. */
  private List<Long> dealCounts(Sku sku) {
    return jdbc.sql("SELECT reserved_qty, sold_qty FROM time_deal_item WHERE sku_id = :s")
        .param("s", sku.skuId())
        .query((rs, n) -> List.of(rs.getLong(1), rs.getLong(2)))
        .single();
  }

  private List<Long> stockOnHandAndReserved(Sku sku) {
    return jdbc.sql("SELECT on_hand, reserved FROM inventory_level WHERE sku_id = :s")
        .param("s", sku.skuId())
        .query((rs, n) -> List.of(rs.getLong(1), rs.getLong(2)))
        .single();
  }
}
