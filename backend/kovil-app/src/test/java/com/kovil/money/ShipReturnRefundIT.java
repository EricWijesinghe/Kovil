package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.returns.api.ReturnDtos.CreateReturnRequest;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnQuoteView;
import com.kovil.returns.api.ReturnReason;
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
    Sku lineB = liveSku(seller, 15_000, 5);
    setCart(buyer, lineA, 1);
    setCart(buyer, lineB, 1);
    UUID coupon = platformCoupon(buyer, 5_000);
    grantPoints(buyer, 2_000);
    UUID orderId = checkout.create(buyer, UUID.randomUUID(), List.of(coupon), 2_000).orderId();
    payAndAwaitPaid(buyer, orderId, 28_000L, "pk_money_ship_1");
    assertThat(captured(orderId)).isEqualTo(28_000L);

    UUID sellerOrder = sellerOrderId(orderId, seller);
    sellerOrders.markPreparing(seller, sellerOrder);
    sellerOrders.markShipped(
        seller, sellerOrder, new ShipmentRequest("CJ_LOGISTICS", "IT-TRACK-D"));
    await(
        "carrier poll marks the seller order DELIVERED",
        DELIVERY_WAIT,
        () -> "DELIVERED".equals(sellerOrderStatus(orderId, seller)));

    ReturnQuoteView quoteA = quote(buyer, orderId, lineA);
    assertThat(quoteA.refundKrw()).isEqualTo(16_001L);
    assertThat(completeReturn(buyer, seller, orderId, lineA)).isEqualTo(quoteA.refundKrw());
    assertThat(lastCancelAmount()).isEqualTo(quoteA.refundKrw());
    assertThat(refunded(orderId)).isEqualTo(16_001L);

    ReturnQuoteView quoteB = quote(buyer, orderId, lineB);
    assertThat(quoteB.refundKrw()).isEqualTo(11_999L);
    assertThat(completeReturn(buyer, seller, orderId, lineB)).isEqualTo(quoteB.refundKrw());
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

  /** Files, approves, picks up, receives and passes one return; returns the refunded amount. */
  private long completeReturn(long buyer, long seller, UUID orderId, Sku sku) {
    UUID returnId =
        returns
            .request(
                buyer,
                orderId,
                new CreateReturnRequest(
                    orderLineId(orderId, sku),
                    ReturnKind.RETURN,
                    ReturnReason.SIZE_MISMATCH,
                    null,
                    1,
                    null,
                    List.of()))
            .id();
    sellerReturns.approve(seller, returnId);
    sellerReturns.schedulePickup(seller, returnId, CarrierCode.CJ_LOGISTICS, "IT-PICKUP");
    sellerReturns.receive(seller, returnId);
    sellerReturns.inspect(seller, returnId, new InspectionRequest(true, null));
    return jdbc.sql("SELECT amount_krw FROM payment_refund WHERE id = :id")
        .param("id", returnId)
        .query(Long.class)
        .single();
  }
}
