package com.kovil.order.api;

import com.kovil.order.api.OrderDtos.AdminOrderItem;
import com.kovil.order.api.OrderDtos.TrackingAnomalyItem;
import com.kovil.order.api.OrderDtos.TrackingAnomalySummary;
import com.kovil.order.internal.OrderService;
import com.kovil.order.internal.TrackingAnomalyService;
import com.kovil.shared.web.CursorPage;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Staff order list, order search and invoice anomaly monitor. Buyers appear as public ids only. */
@RestController
@RequestMapping("/v1/admin/orders")
public class AdminOrderController {

  private static final String READ = "hasAuthority('" + OrderPermissions.ORDER_READ + "')";

  private final OrderService orders;
  private final TrackingAnomalyService anomalies;

  public AdminOrderController(OrderService orders, TrackingAnomalyService anomalies) {
    this.orders = orders;
    this.anomalies = anomalies;
  }

  @GetMapping
  @PreAuthorize(READ)
  public CursorPage<AdminOrderItem> list(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String orderNo,
      @RequestParam(required = false) String trackingNo,
      @RequestParam(required = false) Long sellerId,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return orders.listForStaff(status, orderNo, trackingNo, sellerId, cursor, limit);
  }

  /** Open anomaly counts per category, for the monitor tabs and the dashboard card. */
  @GetMapping("/anomalies/summary")
  @PreAuthorize(READ)
  public TrackingAnomalySummary anomalySummary() {
    return anomalies.summary();
  }

  /** Invoice monitor rows; {@code type} narrows to one category. */
  @GetMapping("/anomalies")
  @PreAuthorize(READ)
  public List<TrackingAnomalyItem> anomalies(
      @RequestParam(required = false) TrackingAnomalyType type) {
    return anomalies.list(type);
  }
}
