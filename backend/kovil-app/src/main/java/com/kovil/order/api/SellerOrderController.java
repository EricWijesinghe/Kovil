package com.kovil.order.api;

import static com.kovil.order.api.OrderPermissions.SELLER_ORDER_READ;
import static com.kovil.order.api.OrderPermissions.SELLER_ORDER_WRITE;

import com.kovil.order.api.OrderDtos.CancelRejectRequest;
import com.kovil.order.api.OrderDtos.CancelRequest;
import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.SellerOrderCounts;
import com.kovil.order.api.OrderDtos.SellerOrderListItem;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.OrderDtos.SoldOutRequest;
import com.kovil.order.internal.SellerOrderListService;
import com.kovil.order.internal.SellerOrderService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Seller fulfilment. Every call is limited to the caller's own order groups (404 otherwise). */
@RestController
@RequestMapping("/v1/seller/orders")
public class SellerOrderController {

  private static final String READ = "hasAuthority('" + SELLER_ORDER_READ + "')";
  private static final String WRITE = "hasAuthority('" + SELLER_ORDER_WRITE + "')";

  private final SellerOrderService service;
  private final SellerOrderListService listing;

  public SellerOrderController(SellerOrderService service, SellerOrderListService listing) {
    this.service = service;
    this.listing = listing;
  }

  /**
   * Own groups, newest first. Optional status tab, period start ({@code since}, ISO instant) and
   * search over the order number and product titles ({@code q}).
   */
  @GetMapping
  @PreAuthorize(READ)
  public CursorPage<SellerOrderListItem> list(
      Authentication authentication,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String since,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return listing.list(Actor.from(authentication).userId(), status, since, q, cursor, limit);
  }

  /** Tab badges: groups per status and pending buyer cancel requests. */
  @GetMapping("/counts")
  @PreAuthorize(READ)
  public SellerOrderCounts counts(Authentication authentication) {
    return listing.counts(Actor.from(authentication).userId());
  }

  /** Courier bulk-upload CSV (UTF-8 with BOM) of the caller's groups still to ship. */
  @GetMapping("/shipping-labels.csv")
  @PreAuthorize(READ)
  public ResponseEntity<String> shippingLabels(Authentication authentication) {
    return ResponseEntity.ok()
        .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"shipping-labels.csv\"")
        .body(service.shippingLabelsCsv(Actor.from(authentication).userId()));
  }

  @PostMapping("/{id}/preparing")
  @PreAuthorize(WRITE)
  public SellerOrder preparing(Authentication authentication, @PathVariable UUID id) {
    return service.markPreparing(Actor.from(authentication).userId(), id);
  }

  @PostMapping("/{id}/sold-out")
  @PreAuthorize(WRITE)
  public SellerOrder soldOut(
      Authentication authentication,
      @PathVariable UUID id,
      @RequestBody(required = false) SoldOutRequest request) {
    return service.markSoldOut(Actor.from(authentication).userId(), id, request);
  }

  @PostMapping("/{id}/shipment")
  @PreAuthorize(WRITE)
  public SellerOrder shipped(
      Authentication authentication, @PathVariable UUID id, @RequestBody ShipmentRequest request) {
    return service.markShipped(Actor.from(authentication).userId(), id, request);
  }

  /** One line ships on its own waybill; the group turns SHIPPED once all its lines have shipped. */
  @PostMapping("/{id}/items/{lineId}/shipment")
  @PreAuthorize(WRITE)
  public SellerOrder itemShipped(
      Authentication authentication,
      @PathVariable UUID id,
      @PathVariable UUID lineId,
      @RequestBody ShipmentRequest request) {
    return service.markItemShipped(Actor.from(authentication).userId(), id, lineId, request);
  }

  @GetMapping("/cancel-requests")
  @PreAuthorize(READ)
  public List<CancelRequest> cancelRequests(Authentication authentication) {
    return service.pendingCancelRequests(Actor.from(authentication).userId());
  }

  /** Approve a buyer's post-confirm cancel: full refund, coupon and points restored. */
  @PostMapping("/cancel-requests/{id}/approve")
  @PreAuthorize(WRITE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void approveCancel(Authentication authentication, @PathVariable UUID id) {
    service.approveCancelRequest(Actor.from(authentication).userId(), id);
  }

  /** Reject only after shipment, with the tracking number on record (S-24); 409/422 otherwise. */
  @PostMapping("/cancel-requests/{id}/reject")
  @PreAuthorize(WRITE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void rejectCancel(
      Authentication authentication,
      @PathVariable UUID id,
      @RequestBody CancelRejectRequest request) {
    service.rejectCancelRequest(Actor.from(authentication).userId(), id, request.trackingNo());
  }

  /** Undo a tracking entry; the service rejects it once the 30-minute window has closed. */
  @DeleteMapping("/{id}/shipment")
  @PreAuthorize(WRITE)
  public SellerOrder undoShipped(Authentication authentication, @PathVariable UUID id) {
    return service.undoShipment(Actor.from(authentication).userId(), id, Instant.now());
  }
}
