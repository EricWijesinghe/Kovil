package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.order.api.OrderDtos.CheckoutOrder;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.OrderDtos.SoldOutRequest;
import com.kovil.order.internal.CheckoutService;
import com.kovil.order.internal.SellerOrderService;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Seller sold-out on a paid order: full refund now, coupon and points restored. Runs in CI. */
class SoldOutRefundIT extends MoneyFlowSupport {

  @Autowired private CheckoutService checkout;
  @Autowired private SellerOrderService sellerOrderService;

  @Test
  void soldOutRefundsInFullAndRestoresCouponAndPoints() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, 30_000, 10);
    setCart(buyer, sku, 1);
    UUID coupon = platformCoupon(buyer, 5_000);
    grantPoints(buyer, 3_000);

    CheckoutOrder order = checkout.create(buyer, UUID.randomUUID(), List.of(coupon), 1_000);
    UUID orderId = order.orderId();
    payAndAwaitPaid(buyer, orderId, order.amountKrw(), "pk_money_soldout_1");
    assertThat(captured(orderId)).isEqualTo(order.amountKrw());

    sellerOrderService.markSoldOut(
        seller, sellerOrderId(orderId, seller), new SoldOutRequest("OUT_OF_STOCK"));

    assertThat(orderStatus(orderId)).isEqualTo("CANCELLED");
    assertThat(soldOutEvents(seller)).isEqualTo(1L);
    assertThat(tossCancels())
        .singleElement()
        .satisfies(c -> assertThat(c.amountKrw()).isEqualTo(captured(orderId)));
    assertThat(refunded(orderId)).isEqualTo(captured(orderId));
    assertThat(unbalancedJournals()).isZero();
    assertThat(ledgerTotal()).isZero();
    assertThat(payableBalance(seller)).isZero();
    assertThat(pointsBalance(buyer)).isEqualTo(3_000L);
    assertThat(couponRedeemedCount(coupon)).isZero();
    assertThat(stockOnHand(sku)).isEqualTo(10L);
  }

  @Test
  void soldOutAfterShipmentIsRejectedAndNothingIsRefunded() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, 30_000, 10);
    setCart(buyer, sku, 1);
    CheckoutOrder order = checkout.create(buyer, UUID.randomUUID(), List.of(), 0);
    UUID orderId = order.orderId();
    payAndAwaitPaid(buyer, orderId, order.amountKrw(), "pk_money_soldout_2");
    sellerOrderService.markPreparing(seller, sellerOrderId(orderId, seller));
    sellerOrderService.markShipped(
        seller, sellerOrderId(orderId, seller), new ShipmentRequest("CJ_LOGISTICS", "1234-5678"));

    assertThatThrownBy(
            () ->
                sellerOrderService.markSoldOut(
                    seller, sellerOrderId(orderId, seller), new SoldOutRequest("OUT_OF_STOCK")))
        .isInstanceOf(ApiException.class);

    assertThat(orderStatus(orderId)).isEqualTo("SHIPPED");
    assertThat(tossCancels()).isEmpty();
  }

  private long soldOutEvents(long seller) {
    return jdbc.sql("SELECT COUNT(*) FROM seller_sold_out_event WHERE seller_user_id = :s")
        .param("s", seller)
        .query(Long.class)
        .single();
  }

  private long couponRedeemedCount(UUID coupon) {
    return jdbc.sql("SELECT redeemed_count FROM promo_coupon WHERE id = :c")
        .param("c", coupon)
        .query(Long.class)
        .single();
  }

  private long stockOnHand(Sku sku) {
    return jdbc.sql("SELECT on_hand FROM inventory_level WHERE sku_id = :s")
        .param("s", sku.skuId())
        .query(Long.class)
        .single();
  }
}
