package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.returns.api.ReturnQuoteView;
import com.kovil.returns.internal.ReturnQuoteService.RequestedLine;
import com.kovil.shipping.api.ShipmentApi;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Ship, deliver, then return the two lines one at a time; each quote equals its Toss cancel. */
class ShipReturnRefundIT extends MoneyFlowSupport {

  @org.springframework.beans.factory.annotation.Autowired private ShipmentApi shipments;

  @Test
  void partialReturnsRefundExactlyTheQuoteAndNeverExceedCapture() {
    long buyer = newUser();
    long seller = newUser();
    Sku lineA = liveSku(seller, 20_000, 5);
    // 50,000 of items reaches the free-shipping threshold, so no shipping is charged.
    Sku lineB = liveSku(seller, 30_000, 5);
    setCart(buyer, lineA, 1);
    setCart(buyer, lineB, 1);
    UUID coupon = platformCoupon(buyer, 5_000);
    grantPoints(buyer, 2_000);
    UUID orderId = checkout.create(buyer, UUID.randomUUID(), List.of(coupon), 2_000).orderId();
    payAndAwaitPaid(buyer, orderId, 43_000L, "pk_money_ship_1");
    assertThat(captured(orderId)).isEqualTo(43_000L);

    UUID sellerOrder = sellerOrderId(orderId, seller);
    sellerOrders.markPreparing(seller, sellerOrder);
    sellerOrders.markShipped(
        seller, sellerOrder, new ShipmentRequest("CJ_LOGISTICS", "IT-TRACK-D"));
    await(
        "carrier poll marks the seller order DELIVERED",
        DELIVERY_WAIT,
        () -> "DELIVERED".equals(sellerOrderStatus(orderId, seller)));

    ReturnQuoteView quoteA = quote(buyer, orderId, lineA);
    assertThat(quoteA.refundKrw()).isEqualTo(17_200L);
    assertThat(completeReturn(buyer, seller, orderId, lineA, null)).isEqualTo(quoteA.refundKrw());
    assertThat(lastCancelAmount()).isEqualTo(quoteA.refundKrw());
    assertThat(refunded(orderId)).isEqualTo(17_200L);

    ReturnQuoteView quoteB = quote(buyer, orderId, lineB);
    assertThat(quoteB.refundKrw()).isEqualTo(25_800L);
    assertThat(completeReturn(buyer, seller, orderId, lineB, null)).isEqualTo(quoteB.refundKrw());
    assertThat(lastCancelAmount()).isEqualTo(quoteB.refundKrw());

    assertThat(refunded(orderId)).isEqualTo(captured(orderId));
    assertThat(unbalancedJournals()).isZero();
    assertThat(ledgerTotal()).isZero();

    // Close the order: the purchase-confirm sweep in the shared test DB must not find our rows.
    shipments.confirmPurchase(buyer, orderId);
    assertThat(sellerOrderStatus(orderId, seller)).isEqualTo("PURCHASE_CONFIRMED");
    assertThat(unbalancedJournals()).isZero();
    assertThat(ledgerTotal()).isZero();
  }

  private ReturnQuoteView quote(long buyer, UUID orderId, Sku sku) {
    return quotes.quote(buyer, orderId, List.of(new RequestedLine(orderLineId(orderId, sku), 1)));
  }
}
