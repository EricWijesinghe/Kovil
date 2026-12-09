package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.api.OrderDtos.OrderStatusEvent;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.payment.api.OrderPaymentSummary;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AdminOrderDetailsTest {

  private static final Instant CREATED = Instant.parse("2026-12-01T01:00:00Z");
  private static final Instant PAID = Instant.parse("2026-12-01T01:05:00Z");
  private static final Instant SHIPPED = Instant.parse("2026-12-02T03:00:00Z");
  private static final Instant REFUNDED = Instant.parse("2026-12-04T05:00:00Z");

  private static OrderRow order(OrderState status) {
    return new OrderRow(
        UUID.randomUUID(),
        "KV-1",
        7L,
        status,
        20_000,
        2_000,
        3_000,
        21_000,
        CREATED,
        CREATED,
        PAID);
  }

  private static SellerOrderRow seller(Instant shippedAt) {
    return new SellerOrderRow(
        UUID.randomUUID(),
        UUID.randomUUID(),
        9L,
        OrderState.SHIPPED,
        20_000,
        null,
        null,
        shippedAt);
  }

  @Test
  void timelineIsOldestFirstAndCoversPaymentShipmentAndRefund() {
    OrderPaymentSummary paid =
        new OrderPaymentSummary(UUID.randomUUID(), "CANCELED", 21_000, 21_000, true, REFUNDED);

    List<OrderStatusEvent> history =
        AdminOrderDetails.history(
            order(OrderState.REFUNDED), List.of(seller(SHIPPED)), List.of(paid));

    assertThat(history)
        .containsExactly(
            new OrderStatusEvent("PENDING_PAYMENT", CREATED),
            new OrderStatusEvent("PAID", PAID),
            new OrderStatusEvent("SHIPPED", SHIPPED),
            new OrderStatusEvent("REFUNDED", REFUNDED));
  }

  @Test
  void unpaidOrderHasOnlyCreation() {
    OrderRow unpaid =
        new OrderRows.OrderRow(
            UUID.randomUUID(),
            "KV-2",
            7L,
            OrderState.PENDING_PAYMENT,
            1,
            0,
            0,
            1,
            CREATED,
            CREATED,
            null);

    assertThat(AdminOrderDetails.history(unpaid, List.of(seller(null)), List.of()))
        .containsExactly(new OrderStatusEvent("PENDING_PAYMENT", CREATED));
  }

  @Test
  void detailSumsRefundsAcrossPayments() {
    OrderPaymentSummary first =
        new OrderPaymentSummary(UUID.randomUUID(), "APPROVED", 10_000, 4_000, false, null);
    OrderPaymentSummary second =
        new OrderPaymentSummary(UUID.randomUUID(), "APPROVED", 11_000, 1_000, true, null);
    UUID buyer = UUID.randomUUID();

    var detail =
        AdminOrderDetails.of(order(OrderState.PAID), buyer, List.of(), List.of(first, second));

    assertThat(detail.refundedKrw()).isEqualTo(5_000);
    assertThat(detail.buyerId()).isEqualTo(buyer);
    assertThat(detail.status()).isEqualTo("PAID");
  }
}
