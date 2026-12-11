package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.cart.api.CartApi;
import com.kovil.cart.api.CartLine;
import com.kovil.order.api.OrderDtos.CheckoutOrder;
import com.kovil.order.api.OrderPaymentApi;
import com.kovil.order.internal.CheckoutService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * A failed payment cancels the order and puts its lines back in the cart, so checkout can run again
 * (C-43).
 */
class CheckoutFailureCartIT extends MoneyFlowSupport {

  @Autowired private CheckoutService checkout;
  @Autowired private OrderPaymentApi orderPayments;
  @Autowired private CartApi cart;

  @Test
  void failedPaymentPutsTheLinesBackInTheCart() {
    long buyer = newUser();
    Sku sku = liveSku(newUser(), 30_000, 10);
    setCart(buyer, sku, 2);
    CheckoutOrder order = checkout.create(buyer, UUID.randomUUID(), List.of(), 0);
    assertThat(cart.checkoutLines(buyer)).isEmpty();

    orderPayments.markPaymentFailed(order.orderId());

    assertThat(orderStatus(order.orderId())).isEqualTo("CANCELLED");
    assertThat(cart.checkoutLines(buyer)).containsExactly(new CartLine(sku.skuId(), 2));
  }
}
