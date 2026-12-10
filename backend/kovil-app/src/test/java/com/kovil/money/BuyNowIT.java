package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.order.api.OrderDtos.BuyNowLine;
import com.kovil.order.api.OrderDtos.CheckoutOrder;
import com.kovil.order.internal.CheckoutService;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Buy-now checkout: explicit lines are priced server-side, held like a cart, and never touch the
 * buyer's server cart.
 */
class BuyNowIT extends MoneyFlowSupport {

  @Autowired private CheckoutService checkout;

  @Test
  void buyNowOrdersOnlyTheRequestedLineAndLeavesTheCartAlone() {
    long buyer = newUser();
    long seller = newUser();
    Sku cartItem = liveSku(seller, 30_000, 10);
    Sku buyNow = liveSku(seller, 25_000, 10);
    setCart(buyer, cartItem, 2);

    CheckoutOrder order =
        checkout.createBuyNow(
            buyer, UUID.randomUUID(), List.of(), 0L, List.of(new BuyNowLine(buyNow.publicId(), 1)));

    assertThat(order.amountKrw()).isEqualTo(25_000L);
    assertThat(cartQty(buyer, cartItem)).isEqualTo(2L);
    assertThat(cartQty(buyer, buyNow)).isZero();
    assertThat(stockOnHandAndReserved(buyNow)).containsExactly(10L, 1L);
    assertThat(stockOnHandAndReserved(cartItem)).containsExactly(10L, 0L);
  }

  @Test
  void buyNowIsPricedFromTheCatalogWithTimeDealSubstituted() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, 30_000, 10);
    timeDeal(sku, 20_000, 5);

    CheckoutOrder order =
        checkout.createBuyNow(
            buyer, UUID.randomUUID(), List.of(), 0L, List.of(new BuyNowLine(sku.publicId(), 2)));

    assertThat(order.amountKrw()).isEqualTo(40_000L);
    assertThat(dealCounts(sku)).containsExactly(2L, 0L);
  }

  @Test
  void unknownSkuIsNotFoundAndNothingIsHeld() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, 30_000, 10);

    assertThatThrownBy(
            () ->
                checkout.createBuyNow(
                    buyer,
                    UUID.randomUUID(),
                    List.of(),
                    0L,
                    List.of(
                        new BuyNowLine(UUID.randomUUID(), 1), new BuyNowLine(sku.publicId(), 1))))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status().value()).isEqualTo(404));

    assertThat(stockOnHandAndReserved(sku)).containsExactly(10L, 0L);
  }

  @Test
  void quantityOverStockFailsWithoutLeavingAHold() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, 30_000, 2);

    assertThatThrownBy(
            () ->
                checkout.createBuyNow(
                    buyer,
                    UUID.randomUUID(),
                    List.of(),
                    0L,
                    List.of(new BuyNowLine(sku.publicId(), 3))))
        .isInstanceOf(ApiException.class);

    assertThat(stockOnHandAndReserved(sku)).containsExactly(2L, 0L);
  }

  @Test
  void quantityOutOfRangeIsRejectedBeforeAnyWork() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, 30_000, 10);

    assertThatThrownBy(
            () ->
                checkout.createBuyNow(
                    buyer,
                    UUID.randomUUID(),
                    List.of(),
                    0L,
                    List.of(new BuyNowLine(sku.publicId(), 0))))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status().value()).isEqualTo(422));
  }

  @Test
  void quantityAboveTheLineLimitIsRejected() {
    long buyer = newUser();
    Sku sku = liveSku(newUser(), 30_000, 500);

    assertThatThrownBy(
            () ->
                checkout.createBuyNow(
                    buyer,
                    UUID.randomUUID(),
                    List.of(),
                    0L,
                    List.of(new BuyNowLine(sku.publicId(), 100))))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status().value()).isEqualTo(422));
    assertThat(stockOnHandAndReserved(sku)).containsExactly(500L, 0L);
  }

  @Test
  void tooManyBuyNowLinesAreRejectedBeforeAnyHold() {
    long buyer = newUser();
    Sku sku = liveSku(newUser(), 30_000, 500);
    List<BuyNowLine> lines =
        java.util.stream.IntStream.range(0, 21)
            .mapToObj(i -> new BuyNowLine(sku.publicId(), 1))
            .toList();

    assertThatThrownBy(() -> checkout.createBuyNow(buyer, UUID.randomUUID(), List.of(), 0L, lines))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status().value()).isEqualTo(422));
    assertThat(stockOnHandAndReserved(sku)).containsExactly(500L, 0L);
  }

  private long cartQty(long buyer, Sku sku) {
    return jdbc.sql(
            "SELECT COALESCE((SELECT ci.qty FROM cart c JOIN cart_item ci ON ci.cart_id = c.id"
                + " WHERE c.user_id = :u AND ci.sku_id = :s), 0)")
        .param("u", buyer)
        .param("s", sku.skuId())
        .query(Long.class)
        .single();
  }

  private List<Long> stockOnHandAndReserved(Sku sku) {
    return jdbc.sql("SELECT on_hand, reserved FROM inventory_level WHERE sku_id = :s")
        .param("s", sku.skuId())
        .query((rs, n) -> List.of(rs.getLong(1), rs.getLong(2)))
        .single();
  }

  private List<Long> dealCounts(Sku sku) {
    return jdbc.sql("SELECT reserved_qty, sold_qty FROM time_deal_item WHERE sku_id = :s")
        .param("s", sku.skuId())
        .query((rs, n) -> List.of(rs.getLong(1), rs.getLong(2)))
        .single();
  }
}
