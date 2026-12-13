package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.cart.api.CartApi;
import com.kovil.cart.api.CartLine;
import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.OrderDtos.CheckoutPreview;
import com.kovil.order.api.PointsRedemptionRule;
import com.kovil.payment.api.PaymentApi;
import com.kovil.promo.api.PromoApi;
import com.kovil.seller.api.SellerShippingFees;
import com.kovil.seller.api.SellerShippingFees.ShippingQuote;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** Checkout charges each seller's own shipping quote, and the preview shows the same total. */
class CheckoutShippingTest {

  private static final long SELLER_A = 100L;
  private static final long SELLER_B = 200L;
  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");

  private CartApi cart;
  private CatalogSkuApi catalog;
  private OrderRepository repo;
  private PromoApi promo;
  private TimeDealApi timeDeals;
  private SellerShippingFees shipping;
  private CheckoutService service;

  @BeforeEach
  void setUp() {
    cart = mock(CartApi.class);
    catalog = mock(CatalogSkuApi.class);
    repo = mock(OrderRepository.class);
    promo = mock(PromoApi.class);
    timeDeals = mock(TimeDealApi.class);
    shipping = mock(SellerShippingFees.class);
    when(cart.checkoutLines(1L)).thenReturn(List.of(new CartLine(10L, 1), new CartLine(20L, 1)));
    when(catalog.findByIds(anyList()))
        .thenReturn(List.of(sku(10L, SELLER_A, 30_000L), sku(20L, SELLER_B, 60_000L)));
    when(timeDeals.activeDealPrices(anyLong(), any())).thenReturn(Map.of());
    when(shipping.quote(eq(SELLER_A), eq(30_000L), anyCollection()))
        .thenReturn(new ShippingQuote(3_000L, 50_000L));
    when(shipping.quote(eq(SELLER_B), eq(60_000L), anyCollection()))
        .thenReturn(new ShippingQuote(0L, 50_000L));
    when(repo.nextOrderNo()).thenReturn("20261209-0001");
    service =
        new CheckoutService(
            cart,
            catalog,
            mock(InventoryApi.class),
            repo,
            mock(ApplicationEventPublisher.class),
            promo,
            timeDeals,
            mock(PaymentApi.class),
            mock(PointsRedemptionRule.class),
            shipping,
            Clock.fixed(NOW, ZoneOffset.UTC),
            limit -> 3L);
  }

  @Test
  void previewAddsEachSellersOwnFee() {
    CheckoutPreview quote = service.preview(1L, List.of(), 0L);

    assertThat(quote.itemsKrw()).isEqualTo(90_000L);
    assertThat(quote.shippingKrw()).isEqualTo(3_000L);
    assertThat(quote.totalKrw()).isEqualTo(93_000L);
  }

  @Test
  void createChargesTheSameShippingAsThePreview() {
    UUID addressId = UUID.randomUUID();

    service.create(1L, addressId, List.of(), 0L);

    verify(repo)
        .insertOrder(
            any(),
            anyString(),
            eq(1L),
            eq(addressId),
            eq(90_000L),
            eq(0L),
            eq(3_000L),
            eq(0L),
            eq(93_000L),
            any(),
            any());
    verify(repo).insertSellerOrder(any(), any(), eq(SELLER_A), eq(30_000L));
    verify(repo).insertSellerOrder(any(), any(), eq(SELLER_B), eq(60_000L));
  }

  private static SkuSnapshot sku(long skuId, long seller, long price) {
    return new SkuSnapshot(
        skuId, UUID.randomUUID(), UUID.randomUUID(), seller, "t", "M", "Black", price, true);
  }
}
