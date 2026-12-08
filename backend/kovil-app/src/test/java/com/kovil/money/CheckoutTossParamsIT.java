package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.order.api.OrderDtos.CheckoutOrder;
import com.kovil.order.internal.CheckoutService;
import com.kovil.payment.api.TossCheckoutParams;
import com.kovil.payment.internal.PaymentErrors;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Checkout hands the Toss SDK server-priced params, and refuses cleanly while Toss is dormant. */
class CheckoutTossParamsIT extends MoneyFlowSupport {

  @Autowired private CheckoutService checkout;

  @Test
  void checkoutReturnsServerPricedTossParamsForTheOrder() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, 30_000, 10);
    setCart(buyer, sku, 2);

    CheckoutOrder order = checkout.create(buyer, UUID.randomUUID(), List.of(), 0);

    TossCheckoutParams toss = order.toss();
    assertThat(order.status()).isEqualTo("CREATED");
    assertThat(toss.clientKey()).isEqualTo("test_ck_money_it");
    assertThat(toss.orderId()).isEqualTo(order.orderId());
    assertThat(toss.amount()).isEqualTo(order.amountKrw()).isEqualTo(60_000L);
    assertThat(toss.orderName()).isEqualTo(order.orderName());
    assertThat(toss.successUrl()).startsWith("https://app.kovilstyle.com/checkout/success");
    assertThat(toss.failUrl()).isEqualTo("https://api.kovilstyle.com/v1/payments/fail");
    assertThat(toss.customerKey()).hasSize(36);
  }

  @Test
  void dormantTossRefusesCheckoutAndHoldsNoStock() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, 30_000, 10);
    setCart(buyer, sku, 1);
    setTossClientKey("");

    assertThatThrownBy(() -> checkout.create(buyer, UUID.randomUUID(), List.of(), 0))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(PaymentErrors.PAYMENTS_NOT_CONFIGURED));

    assertThat(stockOnHandAndReserved(sku)).containsExactly(10L, 0L);
  }

  private List<Long> stockOnHandAndReserved(Sku sku) {
    return jdbc.sql("SELECT on_hand, reserved FROM inventory_level WHERE sku_id = :s")
        .param("s", sku.skuId())
        .query((rs, n) -> List.of(rs.getLong(1), rs.getLong(2)))
        .single();
  }
}
