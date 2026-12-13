package com.kovil.order.api;

import com.kovil.order.api.OrderDtos.AdminOrderDetail;
import com.kovil.order.api.OrderDtos.AdminOrderItem;
import com.kovil.order.api.OrderDtos.TrackingAnomalyItem;
import com.kovil.order.internal.CollectionHoldService;
import com.kovil.order.internal.OrderService;
import com.kovil.order.internal.TrackingAnomalyService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff order list, order search, order detail and invoice anomaly monitor. Buyers are public ids
 * only.
 */
@RestController
@RequestMapping("/v1/admin/orders")
public class AdminOrderController {

  private static final String READ = "hasAuthority('" + OrderPermissions.ORDER_READ + "')";

  private final OrderService orders;
  private static final String HOLD_RELEASE =
      "hasAuthority('" + OrderPermissions.ORDER_HOLD_RELEASE + "')";

  private final TrackingAnomalyService anomalies;
  private final CollectionHoldService holds;

  public AdminOrderController(
      OrderService orders, TrackingAnomalyService anomalies, CollectionHoldService holds) {
    this.orders = orders;
    this.anomalies = anomalies;
    this.holds = holds;
  }

  /** Staff note on releasing a delivered-without-pickup hold (BR-22). */
  public record ReleaseHoldRequest(String note) {}

  /**
   * Releases the BR-22 hold after the seller explained a delivery with no carrier pickup, so 구매확정
   * and settlement can proceed.
   */
  @PostMapping("/anomalies/{sellerOrderId}/release-hold")
  @PreAuthorize(HOLD_RELEASE)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void releaseHold(
      Authentication authentication,
      @PathVariable UUID sellerOrderId,
      @RequestBody ReleaseHoldRequest request) {
    holds.release(Actor.from(authentication), sellerOrderId, request.note());
  }

  @GetMapping
  @PreAuthorize(READ)
  public CursorPage<AdminOrderItem> list(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String orderNo,
      @RequestParam(required = false) String trackingNo,
      @RequestParam(required = false) Long sellerId,
      @RequestParam(required = false) UUID buyerId,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return orders.listForStaff(status, orderNo, trackingNo, sellerId, buyerId, cursor, limit);
  }

  /** Order detail for the search panel: payment receipts, seller groups and shipment. */
  @GetMapping("/{id}")
  @PreAuthorize(READ)
  public AdminOrderDetail detail(@PathVariable("id") UUID id) {
    return orders.adminDetail(id);
  }

  /** Open count per invoice category (every key present, zero when clear). */
  @GetMapping("/anomalies/counts")
  @PreAuthorize(READ)
  public Map<TrackingAnomalyType, Long> anomalyCounts() {
    return anomalies.counts();
  }

  /** Invoice monitor rows; {@code type} narrows to one category. */
  @GetMapping("/anomalies")
  @PreAuthorize(READ)
  public List<TrackingAnomalyItem> anomalies(
      @RequestParam(required = false) TrackingAnomalyType type) {
    return anomalies.list(type);
  }
}
