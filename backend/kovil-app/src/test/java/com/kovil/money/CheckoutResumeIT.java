package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.OrderDtos.CheckoutOrder;
import com.kovil.order.api.OrderDtos.ResumableCheckout;
import com.kovil.order.internal.CheckoutService;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Resuming an unpaid checkout re-checks stock, coupons and amount before payment reopens. */
class CheckoutResumeIT extends MoneyFlowSupport {

  @Autowired private CheckoutService checkout;
  @Autowired private InventoryApi inventory;

  @Test
  void resumeReholdsStockAndExtendsTheReservation() {
    long buyer = newUser();
    Sku sku = liveSku(newUser(), 30_000, 10);
    setCart(buyer, sku, 2);
    CheckoutOrder order = checkout.create(buyer, UUID.randomUUID(), List.of(), 0);

    ResumableCheckout resumed = checkout.resume(buyer, order.orderId());

    assertThat(resumed.totalKrw()).isEqualTo(60_000L);
    assertThat(resumed.expiresAt()).isAfterOrEqualTo(order.expiresAt());
    assertThat(resumed.toss().orderId()).isEqualTo(order.orderId());
    assertThat(resumed.toss().amount()).isEqualTo(60_000L);
    assertThat(resumed.toss().orderName()).isEqualTo(order.orderName());
    assertThat(stockOnHandAndReserved(sku)).containsExactly(10L, 2L);
    assertThat(checkout.resumable(buyer))
        .extracting(ResumableCheckout::orderId)
        .containsExactly(order.orderId());
    assertThat(checkout.resumable(buyer)).allSatisfy(row -> assertThat(row.toss()).isNull());
  }

  @Test
  void resumeWithChangedStockFailsAndKeepsTheOldHold() {
    long buyer = newUser();
    Sku sku = liveSku(newUser(), 30_000, 10);
    setCart(buyer, sku, 2);
    CheckoutOrder order = checkout.create(buyer, UUID.randomUUID(), List.of(), 0);
    // The hold is gone (as if it lapsed) and the seller cut stock below the buyer's quantity.
    inventory.release(order.orderId());
    inventory.setOnHand(sku.skuId(), 1);

    assertThatThrownBy(() -> checkout.resume(buyer, order.orderId()))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(InventoryApi.OUT_OF_STOCK));

    assertThat(orderStatus(order.orderId())).isEqualTo("PENDING_PAYMENT");
    assertThat(stockOnHandAndReserved(sku)).containsExactly(1L, 0L);
  }

  @Test
  void resumeOfAnotherBuyersOrderIsNotFound() {
    long buyer = newUser();
    Sku sku = liveSku(newUser(), 30_000, 10);
    setCart(buyer, sku, 1);
    CheckoutOrder order = checkout.create(buyer, UUID.randomUUID(), List.of(), 0);

    assertThatThrownBy(() -> checkout.resume(newUser(), order.orderId()))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.NOT_FOUND));
  }

  private List<Long> stockOnHandAndReserved(Sku sku) {
    return jdbc.sql("SELECT on_hand, reserved FROM inventory_level WHERE sku_id = :s")
        .param("s", sku.skuId())
        .query((rs, n) -> List.of(rs.getLong(1), rs.getLong(2)))
        .single();
  }
}
