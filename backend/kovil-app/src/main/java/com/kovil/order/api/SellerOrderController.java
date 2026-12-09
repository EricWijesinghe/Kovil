package com.kovil.order.api;

import static com.kovil.order.api.OrderPermissions.SELLER_ORDER_READ;
import static com.kovil.order.api.OrderPermissions.SELLER_ORDER_WRITE;

import com.kovil.order.api.OrderDtos.CancelRejectRequest;
import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.api.OrderDtos.SoldOutRequest;
import com.kovil.order.internal.SellerOrderService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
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
import org.springframework.web.bind.annotation.RestController;

/** Seller fulfilment. Every call is limited to the caller's own order groups (404 otherwise). */
@RestController
@RequestMapping("/v1/seller/orders")
public class SellerOrderController {

  private static final String READ = "hasAuthority('" + SELLER_ORDER_READ + "')";
  private static final String WRITE = "hasAuthority('" + SELLER_ORDER_WRITE + "')";

  private final SellerOrderService service;

  public SellerOrderController(SellerOrderService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(READ)
  public CursorPage<SellerOrder> list(
      Authentication authentication,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.list(Actor.from(authentication).userId(), cursor, limit);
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

  /** Approve a buyer cancel request: full refund now. */
  @PostMapping("/{id}/cancel-request/approve")
  @PreAuthorize(WRITE)
  public SellerOrder approveCancel(Authentication authentication, @PathVariable UUID id) {
    return service.approveCancelRequest(Actor.from(authentication).userId(), id);
  }

  /** Reject a buyer cancel request; only after shipment, with the tracking number. */
  @PostMapping("/{id}/cancel-request/reject")
  @PreAuthorize(WRITE)
  public SellerOrder rejectCancel(
      Authentication authentication,
      @PathVariable UUID id,
      @RequestBody(required = false) CancelRejectRequest request) {
    return service.rejectCancelRequest(Actor.from(authentication).userId(), id, request);
  }

  @PostMapping("/{id}/shipment")
  @PreAuthorize(WRITE)
  public SellerOrder shipped(
      Authentication authentication, @PathVariable UUID id, @RequestBody ShipmentRequest request) {
    return service.markShipped(Actor.from(authentication).userId(), id, request);
  }

  /** Undo a tracking entry; the service rejects it once the 30-minute window has closed. */
  @DeleteMapping("/{id}/shipment")
  @PreAuthorize(WRITE)
  public SellerOrder undoShipped(Authentication authentication, @PathVariable UUID id) {
    return service.undoShipment(Actor.from(authentication).userId(), id, Instant.now());
  }
}
