package com.kovil.order.internal;

import static com.kovil.order.internal.OrderState.PENDING_PAYMENT;

import com.kovil.cart.api.CartApi;
import com.kovil.cart.api.CartLine;
import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.OrderDtos.BuyNowLine;
import com.kovil.order.api.OrderDtos.CheckoutOrder;
import com.kovil.order.api.OrderDtos.CheckoutPreview;
import com.kovil.order.api.OrderDtos.DeliveryNote;
import com.kovil.order.api.OrderDtos.ResumableCheckout;
import com.kovil.order.api.OrderEvents.OrderPlaced;
import com.kovil.order.api.OrderEvents.PointsSpendRequested;
import com.kovil.order.api.PointsRedemptionRule;
import com.kovil.order.internal.CheckoutPricing.PricedCart;
import com.kovil.order.internal.CheckoutPricing.PricedLine;
import com.kovil.order.internal.OrderRows.NewLine;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.payment.api.PaymentApi;
import com.kovil.payment.api.TossCheckoutParams;
import com.kovil.promo.api.PromoApi;
import com.kovil.seller.api.SellerShippingFees;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.system.api.SettingValues;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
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

  static final String UNPAID_TTL_KEY = "orders.unpaidTtlMinutes";
  static final int RESUME_LIMIT = 10;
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
  private final SellerShippingFees sellerShipping;
  private final Clock clock;
  private final SettingValues settings;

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
      SellerShippingFees sellerShipping,
      Clock clock,
      SettingValues settings) {
    this.settings = settings;
    this.loyalty = loyalty;
    this.sellerShipping = sellerShipping;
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
    return create(buyerId, addressId, couponIds, points, null);
  }

  /** Cart checkout with the buyer's delivery memo. */
  @Transactional
  public CheckoutOrder create(
      long buyerId, UUID addressId, List<UUID> couponIds, long points, DeliveryNote note) {
    requireAddressAndPoints(addressId, points);
    requireOpenOrderRoom(buyerId);
    return place(buyerId, addressId, couponIds, points, note, checkoutLines(buyerId), true);
  }

  /** Buy-now without a delivery memo. */
  @Transactional
  public CheckoutOrder createBuyNow(
      long buyerId, UUID addressId, List<UUID> couponIds, long points, List<BuyNowLine> items) {
    return createBuyNow(buyerId, addressId, couponIds, points, null, items);
  }

  /**
   * Buy-now: checks out only the given lines, priced from the catalog like a cart. The server cart
   * is neither read nor cleared, so the buyer's cart survives the order.
   */
  @Transactional
  public CheckoutOrder createBuyNow(
      long buyerId,
      UUID addressId,
      List<UUID> couponIds,
      long points,
      DeliveryNote note,
      List<BuyNowLine> items) {
    requireAddressAndPoints(addressId, points);
    requireOpenOrderRoom(buyerId);
    return place(buyerId, addressId, couponIds, points, note, buyNowLines(items), false);
  }

  private CheckoutOrder place(
      long buyerId,
      UUID addressId,
      List<UUID> couponIds,
      long points,
      DeliveryNote note,
      List<CartLine> lines,
      boolean fromCart) {
    Map<Long, SkuSnapshot> skus = skusOf(lines);
    Map<Long, Long> deals = timeDeals.activeDealPrices(buyerId, skus.keySet());
    PricedCart priced = CheckoutPricing.price(lines, CheckoutPricing.withDealPrices(skus, deals));
    UUID orderId = Ids.newUuidV7();
    Instant expires = clock.instant().plus(holdTtl());
    inventory.hold(orderId, qtyBySku(lines), expires);
    // Reserve only the deal-priced SKUs: a lost quota fails checkout, never underprices it.
    timeDeals.reserve(orderId, buyerId, dealQty(lines, deals));
    // Reserves the coupons in the same transaction: a failed checkout gives the quota back.
    long discount = promo.reserve(orderId, buyerId, couponIds, promoLines(priced));
    Map<Long, Long> fees = shippingBySeller(priced);
    long shippingKrw = sum(fees);
    long beforePoints = priced.itemsKrw() - discount + shippingKrw;
    if (points > 0) {
      // Sync listener: a refused spend (balance or cap) rolls the whole checkout back.
      events.publishEvent(new PointsSpendRequested(orderId, buyerId, points, beforePoints));
    }
    long total = beforePoints - points;
    repo.insertOrder(
        orderId,
        repo.nextOrderNo(),
        buyerId,
        addressId,
        priced.itemsKrw(),
        discount,
        shippingKrw,
        points,
        total,
        expires,
        DeliveryMemo.render(note));
    writeGroups(orderId, priced);
    if (fromCart) {
      cart.clear(buyerId);
    }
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
    requirePoints(points);
    return quote(buyerId, couponIds, points, checkoutLines(buyerId));
  }

  /** Buy-now quote: same rules as {@link #preview}, for the given lines only. */
  @Transactional(readOnly = true)
  public CheckoutPreview previewBuyNow(
      long buyerId, List<UUID> couponIds, long points, List<BuyNowLine> items) {
    requirePoints(points);
    return quote(buyerId, couponIds, points, buyNowLines(items));
  }

  private CheckoutPreview quote(
      long buyerId, List<UUID> couponIds, long points, List<CartLine> lines) {
    PricedCart priced = CheckoutPricing.price(lines, pricedSkus(buyerId, lines));
    List<PromoApi.Line> promoCart = promoLines(priced);
    List<UUID> chosen =
        couponIds == null ? promo.bestCombination(buyerId, promoCart).couponIds() : couponIds;
    long discount = promo.preview(buyerId, chosen, promoCart);
    long shippingKrw = sum(shippingBySeller(priced));
    long beforePoints = priced.itemsKrw() - discount + shippingKrw;
    if (points > 0) {
      loyalty.requireRedeemable(points, beforePoints);
    }
    boolean cosmetics = catalog.anyCosmetics(lines.stream().map(CartLine::skuId).toList());
    return new CheckoutPreview(
        priced.itemsKrw(), discount, shippingKrw, beforePoints - points, points, chosen, cosmetics);
  }

  /** Unpaid orders whose payment can still be reopened, for the resume banner. */
  @Transactional(readOnly = true)
  public List<ResumableCheckout> resumable(long buyerId) {
    return repo.pendingForBuyer(buyerId, clock.instant(), RESUME_LIMIT).stream()
        .filter(o -> payments.resumable(o.id()))
        .map(
            o ->
                new ResumableCheckout(
                    o.id(),
                    o.totalKrw(),
                    o.reservationExpiresAt(),
                    !promo.reservedCouponIds(o.id()).isEmpty(),
                    null))
        .toList();
  }

  /**
   * Re-checks an unpaid order before its payment reopens: stock is held again, coupons are reserved
   * again, and the amount must match what the buyer was shown. Any failure throws, which rolls the
   * whole re-check back, so the old hold and reservations stay as they were.
   */
  @Transactional
  public ResumableCheckout resume(long buyerId, UUID orderId) {
    OrderRow order =
        repo.lockOrder(orderId)
            .filter(o -> o.buyerId() == buyerId && o.status() == PENDING_PAYMENT)
            .filter(o -> o.reservationExpiresAt().isAfter(clock.instant()))
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found"));
    if (!payments.resumable(orderId)) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.ORDER_STATE_CONFLICT, "Payment can no longer be resumed");
    }
    List<CartLine> lines = orderLines(orderId);
    PricedCart priced = CheckoutPricing.price(lines, pricedSkus(buyerId, lines));
    Instant until = clock.instant().plus(holdTtl());
    // Renews the live hold: a lapsed or released hold throws OUT_OF_STOCK and rolls the re-check
    // back.
    inventory.renewHold(orderId, qtyBySku(lines), until);
    // shortcut: time-deal quota stays reserved for the order; a lapsed deal shows up as
    // PRICE_CHANGED.
    List<UUID> coupons = promo.reservedCouponIds(orderId);
    promo.release(orderId);
    long discount = promo.reserve(orderId, buyerId, coupons, promoLines(priced));
    long shippingKrw = sum(shippingBySeller(priced));
    if (!ResumeRecheck.amountUnchanged(order, priced.itemsKrw(), discount, shippingKrw)) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.PRICE_CHANGED, "Price changed, check out again");
    }
    repo.extendReservation(orderId, until);
    payments.extendIntent(orderId, until);
    // Throws when Toss is dormant, so the re-check rolls back and the buyer keeps the old hold.
    TossCheckoutParams toss =
        payments.resumeParams(orderId, buyerId, order.totalKrw(), orderName(priced));
    return new ResumableCheckout(orderId, order.totalKrw(), until, !coupons.isEmpty(), toss);
  }

  /** The order's lines as cart lines, so checkout pricing and stock hold run on the same shape. */
  private List<CartLine> orderLines(UUID orderId) {
    return repo.lines(orderId).stream()
        .map(
            line ->
                new CartLine(
                    catalog
                        .findByPublicId(line.skuPublicId())
                        .map(SkuSnapshot::skuId)
                        .orElseThrow(
                            () ->
                                new ApiException(
                                    HttpStatus.CONFLICT,
                                    ErrorCode.SKU_UNAVAILABLE,
                                    "Item is no longer sold")),
                    line.qty()))
        .toList();
  }

  private static void requireAddressAndPoints(UUID addressId, long points) {
    if (addressId == null) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "addressId is required");
    }
    requirePoints(points);
  }

  static final String MAX_OPEN_PER_USER_KEY = "orders.maxOpenPerUser";

  /** Stock hold for an unpaid order, from the owner-tunable setting (default 15 minutes). */
  private Duration holdTtl() {
    return Duration.ofMinutes(settings.resolveLong(UNPAID_TTL_KEY));
  }

  /**
   * Caps unpaid orders per buyer (setting orders.maxOpenPerUser). The per-buyer advisory lock is
   * held until commit, so concurrent checkouts count one at a time. Lapsed holds do not count: the
   * expiry job releases their stock and moves them to CANCELLED.
   */
  private void requireOpenOrderRoom(long buyerId) {
    repo.lockBuyerCheckout(buyerId);
    long max = settings.resolveLong(MAX_OPEN_PER_USER_KEY);
    if (repo.countOpenPending(buyerId, clock.instant()) >= max) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.UNPAID_ORDER_LIMIT,
          "You have " + max + " unpaid orders. Pay for one or wait for its hold to expire.");
    }
  }

  private static void requirePoints(long points) {
    if (points < 0) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "points must be >= 0");
    }
  }

  /**
   * Same per-line limit as the cart (CartService.MAX_QTY); a buy-now order is bounded in lines too.
   */
  static final int BUY_NOW_MAX_QTY = 99;

  static final int BUY_NOW_MAX_LINES = 20;

  /**
   * Resolves buy-now lines to internal SKUs. Quantities are bounded and duplicates merged. A SKU
   * that is unknown or not purchasable is NOT_FOUND, as in the cart. Stock is checked by the hold.
   */
  List<CartLine> buyNowLines(List<BuyNowLine> items) {
    if (items.size() > BUY_NOW_MAX_LINES) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "at most " + BUY_NOW_MAX_LINES + " items");
    }
    Map<Long, Integer> qty = new LinkedHashMap<>();
    for (BuyNowLine item : items) {
      if (item == null || item.skuId() == null) {
        throw new ApiException(
            HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "skuId is required");
      }
      if (item.qty() < 1 || item.qty() > BUY_NOW_MAX_QTY) {
        throw new ApiException(
            HttpStatus.UNPROCESSABLE_CONTENT,
            ErrorCode.VALIDATION_FAILED,
            "qty must be between 1 and " + BUY_NOW_MAX_QTY);
      }
      SkuSnapshot sku =
          catalog
              .findByPublicId(item.skuId())
              .filter(SkuSnapshot::purchasable)
              .orElseThrow(
                  () -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found"));
      int total = qty.merge(sku.skuId(), item.qty(), Integer::sum);
      if (total > BUY_NOW_MAX_QTY) {
        throw new ApiException(
            HttpStatus.UNPROCESSABLE_CONTENT,
            ErrorCode.VALIDATION_FAILED,
            "qty must be between 1 and " + BUY_NOW_MAX_QTY);
      }
    }
    return qty.entrySet().stream().map(e -> new CartLine(e.getKey(), e.getValue())).toList();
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

  /** Each seller's buyer shipping fee, quoted on that seller's sub-total before coupons. */
  private Map<Long, Long> shippingBySeller(PricedCart priced) {
    Map<Long, Long> fees = new LinkedHashMap<>();
    priced
        .bySeller()
        .forEach(
            (sellerId, lines) ->
                fees.put(
                    sellerId,
                    sellerShipping.quote(sellerId, CheckoutPricing.subtotal(lines)).feeKrw()));
    return fees;
  }

  private static long sum(Map<Long, Long> fees) {
    return fees.values().stream().mapToLong(Long::longValue).sum();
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
