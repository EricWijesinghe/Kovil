package com.kovil.order.internal;

import com.kovil.cart.api.CartApi;
import com.kovil.cart.api.CartLine;
import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.OrderDtos.CheckoutOrder;
import com.kovil.order.api.OrderDtos.CheckoutPreview;
import com.kovil.order.api.OrderEvents.OrderPlaced;
import com.kovil.order.api.OrderEvents.PointsSpendRequested;
import com.kovil.order.api.PointsRedemptionRule;
import com.kovil.order.internal.CheckoutPricing.PricedCart;
import com.kovil.order.internal.CheckoutPricing.PricedLine;
import com.kovil.order.internal.OrderRows.NewLine;
import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.api.TossCheckoutParams;
import com.kovil.promo.api.PromoApi;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Checkout (saga S1 to S3): price from the catalog, hold stock for 15 minutes, write one order with
 * one group per seller, clear the cart. Payment is a later step; the order waits in
 * PENDING_PAYMENT.
 */
@Service
public class CheckoutService {

  static final Duration HOLD_TTL = Duration.ofMinutes(15);
  private static final String ORDER_NAME_SEPARATOR = " 외 ";

  private final CartApi cart;
  private final CatalogSkuApi catalog;
  private final InventoryApi inventory;
  private final OrderRepository repo;
  private final ApplicationEventPublisher events;
  private final PromoApi promo;
  private final TimeDealApi timeDeals;
  private final PaymentApi payments;
  private final PointsRedemptionRule loyalty;
  private final Clock clock;

  CheckoutService(
      CartApi cart,
      CatalogSkuApi catalog,
      InventoryApi inventory,
      OrderRepository repo,
      ApplicationEventPublisher events,
      PromoApi promo,
      TimeDealApi timeDeals,
      PaymentApi payments,
      PointsRedemptionRule loyalty,
      Clock clock) {
    this.loyalty = loyalty;
    this.payments = payments;
    this.promo = promo;
    this.timeDeals = timeDeals;
    this.cart = cart;
    this.catalog = catalog;
    this.inventory = inventory;
    this.repo = repo;
    this.events = events;
    this.clock = clock;
  }

  @Transactional
  public CheckoutOrder create(long buyerId, UUID addressId, List<UUID> couponIds, long points) {
    if (addressId == null) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "addressId is required");
    }
    if (points < 0) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "points must be >= 0");
    }
    List<CartLine> lines = checkoutLines(buyerId);
    Map<Long, SkuSnapshot> skus = skusOf(lines);
    Map<Long, Long> deals = timeDeals.activeDealPrices(buyerId, skus.keySet());
    PricedCart priced = CheckoutPricing.price(lines, CheckoutPricing.withDealPrices(skus, deals));
    UUID orderId = Ids.newUuidV7();
    Instant expires = clock.instant().plus(HOLD_TTL);
    inventory.hold(orderId, qtyBySku(lines), expires);
    // Reserve only the deal-priced SKUs: a lost quota fails checkout, never underprices it.
    timeDeals.reserve(orderId, buyerId, dealQty(lines, deals));
    // Reserves the coupons in the same transaction: a failed checkout gives the quota back.
    long discount = promo.reserve(orderId, buyerId, couponIds, promoLines(priced));
    long beforePoints = priced.itemsKrw() - discount;
    if (points > 0) {
      // Sync listener: a refused spend (balance or cap) rolls the whole checkout back.
      events.publishEvent(new PointsSpendRequested(orderId, buyerId, points, beforePoints));
    }
    long total = beforePoints - points;
    // shortcut: shipping fee is 0 until its rules land.
    repo.insertOrder(
        orderId,
        repo.nextOrderNo(),
        buyerId,
        addressId,
        priced.itemsKrw(),
        discount,
        points,
        total,
        expires);
    writeGroups(orderId, priced);
    cart.clear(buyerId);
    String name = orderName(priced);
    // Throws when Toss is dormant, so the transaction rolls back: stock, coupons and cart stay as
    // they were.
    TossCheckoutParams toss = payments.openIntent(orderId, buyerId, total, name);
    events.publishEvent(new OrderPlaced(orderId, buyerId, total, expires));
    return new CheckoutOrder(orderId, "CREATED", total, name, expires, toss);
  }

  /**
   * Totals the cart with coupons and points applied, reserving nothing. Null couponIds picks the
   * largest-discount combination; the chosen ids come back so checkout can send the same ones.
   */
  @Transactional(readOnly = true)
  public CheckoutPreview preview(long buyerId, List<UUID> couponIds, long points) {
    if (points < 0) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "points must be >= 0");
    }
    List<CartLine> lines = checkoutLines(buyerId);
    PricedCart priced = CheckoutPricing.price(lines, pricedSkus(buyerId, lines));
    List<PromoApi.Line> promoCart = promoLines(priced);
    List<UUID> chosen =
        couponIds == null ? promo.bestCombination(buyerId, promoCart).couponIds() : couponIds;
    long discount = promo.preview(buyerId, chosen, promoCart);
    long beforePoints = priced.itemsKrw() - discount;
    if (points > 0) {
      loyalty.requireRedeemable(points, beforePoints);
    }
    return new CheckoutPreview(priced.itemsKrw(), discount, beforePoints - points, points, chosen);
  }

  private List<CartLine> checkoutLines(long buyerId) {
    List<CartLine> lines = cart.checkoutLines(buyerId);
    if (lines.isEmpty()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.CART_EMPTY, "Cart is empty");
    }
    return lines;
  }

  private static List<PromoApi.Line> promoLines(PricedCart priced) {
    return priced.bySeller().entrySet().stream()
        .flatMap(
            group ->
                group.getValue().stream()
                    .map(
                        line ->
                            new PromoApi.Line(
                                group.getKey(), line.sku().productPublicId(), line.lineTotalKrw())))
        .toList();
  }

  /** Catalog prices with any live time-deal price substituted for the lines the buyer can deal. */
  private Map<Long, SkuSnapshot> pricedSkus(long buyerId, List<CartLine> lines) {
    Map<Long, SkuSnapshot> skus = skusOf(lines);
    return CheckoutPricing.withDealPrices(skus, timeDeals.activeDealPrices(buyerId, skus.keySet()));
  }

  private Map<Long, SkuSnapshot> skusOf(List<CartLine> lines) {
    Map<Long, SkuSnapshot> byId = new HashMap<>();
    catalog
        .findByIds(lines.stream().map(CartLine::skuId).toList())
        .forEach(s -> byId.put(s.skuId(), s));
    return byId;
  }

  private static Map<Long, Integer> dealQty(List<CartLine> lines, Map<Long, Long> deals) {
    Map<Long, Integer> qty = qtyBySku(lines);
    qty.keySet().retainAll(deals.keySet());
    return qty;
  }

  private static Map<Long, Integer> qtyBySku(List<CartLine> lines) {
    Map<Long, Integer> qty = new HashMap<>();
    lines.forEach(l -> qty.put(l.skuId(), l.qty()));
    return qty;
  }

  private void writeGroups(UUID orderId, PricedCart priced) {
    for (Map.Entry<Long, List<PricedLine>> group : priced.bySeller().entrySet()) {
      UUID sellerOrderId = Ids.newUuidV7();
      repo.insertSellerOrder(
          sellerOrderId, orderId, group.getKey(), CheckoutPricing.subtotal(group.getValue()));
      for (PricedLine line : group.getValue()) {
        repo.insertLine(newLine(orderId, sellerOrderId, line));
      }
    }
  }

  private static NewLine newLine(UUID orderId, UUID sellerOrderId, PricedLine line) {
    SkuSnapshot sku = line.sku();
    return new NewLine(
        Ids.newUuidV7(),
        orderId,
        sellerOrderId,
        sku.skuId(),
        sku.skuPublicId(),
        sku.productTitle(),
        sku.size(),
        sku.color(),
        line.qty(),
        sku.priceKrw(),
        line.lineTotalKrw());
  }

  private static String orderName(PricedCart priced) {
    String first = priced.bySeller().values().iterator().next().get(0).sku().productTitle();
    int lineCount = priced.bySeller().values().stream().mapToInt(List::size).sum();
    return lineCount > 1 ? first + ORDER_NAME_SEPARATOR + (lineCount - 1) + "건" : first;
  }
}
