package com.kovil.order.api;

import com.kovil.order.api.OrderDtos.CheckoutPreview;
import com.kovil.order.api.OrderDtos.CheckoutPreviewRequest;
import com.kovil.order.api.OrderDtos.CheckoutRequest;
import com.kovil.order.api.OrderDtos.Order;
import com.kovil.order.api.OrderDtos.OrderCancelRequest;
import com.kovil.order.api.OrderDtos.OrderSummary;
import com.kovil.order.api.OrderDtos.ResumableCheckout;
import com.kovil.order.internal.CheckoutService;
import com.kovil.order.internal.OrderService;
import com.kovil.payment.api.RefundAccount;
import com.kovil.shared.idempotency.IdempotencyOutcome;
import com.kovil.shared.idempotency.IdempotencyService;
import com.kovil.shared.idempotency.IdempotentReplies;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

/** Buyer checkout, order reads and cancel. POST money endpoints require Idempotency-Key. */
@RestController
@RequestMapping("/v1/orders")
public class OrderController {

  private static final String PLACE = "hasAuthority('" + OrderPermissions.ORDER_PLACE + "')";

  private final CheckoutService checkout;
  private final OrderService orders;
  private final IdempotencyService idempotency;
  private final ObjectMapper json;
  private final RateLimiter limiter;

  public OrderController(
      CheckoutService checkout,
      OrderService orders,
      IdempotencyService idempotency,
      ObjectMapper json,
      RateLimiter limiter) {
    this.checkout = checkout;
    this.orders = orders;
    this.idempotency = idempotency;
    this.json = json;
    this.limiter = limiter;
  }

  /**
   * Absent items means cart checkout. An explicit empty list is refused: a buy-now client that
   * built an empty list by mistake must not fall through to checking out the whole cart.
   */
  private static List<OrderDtos.BuyNowLine> buyNowItems(List<OrderDtos.BuyNowLine> items) {
    if (items == null) {
      return List.of();
    }
    if (items.isEmpty()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "items must not be empty; omit items to check out the cart");
    }
    return items;
  }

  @PostMapping
  @PreAuthorize(PLACE)
  public ResponseEntity<String> checkout(
      Authentication authentication,
      @RequestHeader("Idempotency-Key") String key,
      @RequestBody CheckoutRequest request) {
    long buyer = Actor.from(authentication).userId();
    List<UUID> coupons = Objects.requireNonNullElse(request.couponIds(), List.of());
    long points = Objects.requireNonNullElse(request.points(), 0L);
    limiter.consume(String.valueOf(buyer), OrderRateLimits.PLACE);
    List<OrderDtos.BuyNowLine> items = buyNowItems(request.items());
    String body =
        request.addressId()
            + "|"
            + coupons
            + "|"
            + points
            + "|"
            + request.deliveryNote()
            + "|"
            + items;
    IdempotencyOutcome outcome =
        idempotency.run(
            buyer,
            "POST /v1/orders",
            key,
            body,
            () ->
                IdempotentReplies.stored(
                    json,
                    HttpStatus.CREATED,
                    items.isEmpty()
                        ? checkout.create(
                            buyer, request.addressId(), coupons, points, request.deliveryNote())
                        : checkout.createBuyNow(
                            buyer,
                            request.addressId(),
                            coupons,
                            points,
                            request.deliveryNote(),
                            items)));
    return IdempotentReplies.replay(outcome.response());
  }

  @PostMapping("/preview")
  @PreAuthorize(PLACE)
  public CheckoutPreview preview(
      Authentication authentication, @RequestBody CheckoutPreviewRequest request) {
    long buyer = Actor.from(authentication).userId();
    limiter.consume(String.valueOf(buyer), OrderRateLimits.PREVIEW);
    long points = Objects.requireNonNullElse(request.points(), 0L);
    List<OrderDtos.BuyNowLine> items = buyNowItems(request.items());
    return items.isEmpty()
        ? checkout.preview(buyer, request.couponIds(), points)
        : checkout.previewBuyNow(buyer, request.couponIds(), points, items);
  }

  @GetMapping
  @PreAuthorize(PLACE)
  public CursorPage<OrderSummary> list(
      Authentication authentication,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return orders.list(Actor.from(authentication).userId(), cursor, limit);
  }

  /** Unpaid orders the buyer can pay now (resume banner). */
  @GetMapping("/resumable")
  @PreAuthorize(PLACE)
  public List<ResumableCheckout> resumable(Authentication authentication) {
    return checkout.resumable(Actor.from(authentication).userId());
  }

  /** Re-checks an unpaid order (stock, coupons, amount) before its payment reopens. */
  @PostMapping("/{id}/resume")
  @PreAuthorize(PLACE)
  public ResumableCheckout resume(Authentication authentication, @PathVariable UUID id) {
    return checkout.resume(Actor.from(authentication).userId(), id);
  }

  @GetMapping("/{id}")
  @PreAuthorize(PLACE)
  public Order get(Authentication authentication, @PathVariable UUID id) {
    return orders.get(Actor.from(authentication).userId(), id);
  }

  @PostMapping("/{id}/cancel")
  @PreAuthorize(PLACE)
  public ResponseEntity<String> cancel(
      Authentication authentication,
      @PathVariable UUID id,
      @RequestHeader("Idempotency-Key") String key,
      @RequestBody(required = false) OrderCancelRequest request) {
    long buyer = Actor.from(authentication).userId();
    String reason = request == null ? null : request.reasonCode();
    RefundAccount account =
        request == null || request.refundAccount() == null
            ? null
            : request.refundAccount().toAccount();
    // Fingerprint only: the account itself is not stored with the idempotency record.
    String body = id + "|" + reason + "|" + (account == null ? "" : account.hashCode());
    IdempotencyOutcome outcome =
        idempotency.run(
            buyer,
            "POST /v1/orders/{id}/cancel",
            key,
            body,
            () ->
                IdempotentReplies.stored(
                    json, HttpStatus.OK, orders.cancel(buyer, id, reason, account)));
    return IdempotentReplies.replay(outcome.response());
  }
}
