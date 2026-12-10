package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.order.api.OrderDtos.BuyNowLine;
import com.kovil.order.api.OrderDtos.CheckoutOrder;
import com.kovil.order.internal.CheckoutService;
import com.kovil.order.internal.OrderService;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Unpaid-order cap per buyer (orders.maxOpenPerUser, default 3) and the release of a lapsed hold.
 * Uses buy-now lines so each order holds exactly one unit of one SKU.
 */
class UnpaidOrderLimitIT extends MoneyFlowSupport {

  private static final int CAP = 3;

  @Autowired private CheckoutService checkout;
  @Autowired private OrderService orders;

  @Test
  void fourthOpenOrderIsRefusedAndHoldsNothing() {
    long buyer = newUser();
    Sku sku = liveSku(newUser(), 30_000, 10);
    for (int i = 0; i < CAP; i++) {
      placeOne(buyer, sku);
    }

    assertThatThrownBy(() -> placeOne(buyer, sku))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status().value()).isEqualTo(409);
              assertThat(e.code()).isEqualTo(ErrorCode.UNPAID_ORDER_LIMIT);
            });

    assertThat(stockOnHandAndReserved(sku)).containsExactly(10L, (long) CAP);
  }

  @Test
  void lapsedHoldIsReleasedAndFreesTheSlot() {
    long buyer = newUser();
    Sku sku = liveSku(newUser(), 30_000, 10);
    UUID first = placeOne(buyer, sku);
    for (int i = 1; i < CAP; i++) {
      placeOne(buyer, sku);
    }
    jdbc.sql(
            "UPDATE orders SET reservation_expires_at = now() - interval '1 minute' WHERE id = :id")
        .param("id", first)
        .update();

    orders.expireIfPending(first);

    assertThat(orderStatus(first)).isEqualTo("CANCELLED");
    assertThat(stockOnHandAndReserved(sku)).containsExactly(10L, (long) CAP - 1);
    placeOne(buyer, sku);
    assertThat(stockOnHandAndReserved(sku)).containsExactly(10L, (long) CAP);
  }

  private UUID placeOne(long buyer, Sku sku) {
    CheckoutOrder order =
        checkout.createBuyNow(
            buyer, UUID.randomUUID(), List.of(), 0L, List.of(new BuyNowLine(sku.publicId(), 1)));
    return order.orderId();
  }

  private List<Long> stockOnHandAndReserved(Sku sku) {
    return jdbc.sql("SELECT on_hand, reserved FROM inventory_level WHERE sku_id = :s")
        .param("s", sku.skuId())
        .query((rs, n) -> List.of(rs.getLong(1), rs.getLong(2)))
        .single();
  }
}
