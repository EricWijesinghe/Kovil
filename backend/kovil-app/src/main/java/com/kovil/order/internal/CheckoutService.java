package com.kovil.order.internal;

import com.kovil.cart.api.CartApi;
import com.kovil.cart.api.CartLine;
import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.OrderDtos.CheckoutOrder;
import com.kovil.order.api.OrderEvents.OrderPlaced;
import com.kovil.order.internal.CheckoutPricing.PricedCart;
import com.kovil.order.internal.CheckoutPricing.PricedLine;
import com.kovil.order.internal.OrderRows.NewLine;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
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
  private final Clock clock;

  CheckoutService(
      CartApi cart,
      CatalogSkuApi catalog,
      InventoryApi inventory,
      OrderRepository repo,
      ApplicationEventPublisher events,
      Clock clock) {
    this.cart = cart;
    this.catalog = catalog;
    this.inventory = inventory;
    this.repo = repo;
    this.events = events;
    this.clock = clock;
  }

  @Transactional
  public CheckoutOrder create(long buyerId, UUID addressId) {
    if (addressId == null) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "addressId is required");
    }
    List<CartLine> lines = cart.checkoutLines(buyerId);
    if (lines.isEmpty()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.CART_EMPTY, "Cart is empty");
    }
    PricedCart priced = CheckoutPricing.price(lines, skusOf(lines));
    UUID orderId = Ids.newUuidV7();
    Instant expires = clock.instant().plus(HOLD_TTL);
    inventory.hold(orderId, qtyBySku(lines), expires);
    String orderNo = repo.nextOrderNo();
    // shortcut: discount (F05-04 coupon hook) and shipping fee are 0 until their rules land.
    repo.insertOrder(
        orderId, orderNo, buyerId, addressId, priced.itemsKrw(), priced.itemsKrw(), expires);
    writeGroups(orderId, priced);
    cart.clear(buyerId);
    events.publishEvent(new OrderPlaced(orderId, buyerId, priced.itemsKrw(), expires));
    return new CheckoutOrder(
        orderId, "PENDING_PAYMENT", priced.itemsKrw(), orderName(priced), expires);
  }

  private Map<Long, SkuSnapshot> skusOf(List<CartLine> lines) {
    Map<Long, SkuSnapshot> byId = new HashMap<>();
    catalog
        .findByIds(lines.stream().map(CartLine::skuId).toList())
        .forEach(s -> byId.put(s.skuId(), s));
    return byId;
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
