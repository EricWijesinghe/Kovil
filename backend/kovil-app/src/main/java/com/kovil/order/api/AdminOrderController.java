package com.kovil.order.api;

import com.kovil.order.api.OrderDtos.AdminOrderItem;
import com.kovil.order.internal.OrderService;
import com.kovil.shared.web.CursorPage;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Staff order list. Buyers appear as public ids only; no contact or address fields. */
@RestController
@RequestMapping("/v1/admin/orders")
public class AdminOrderController {

  private static final String READ = "hasAuthority('" + OrderPermissions.ORDER_READ + "')";

  private final OrderService orders;

  public AdminOrderController(OrderService orders) {
    this.orders = orders;
  }

  @GetMapping
  @PreAuthorize(READ)
  public CursorPage<AdminOrderItem> list(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String orderNo,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return orders.listForStaff(status, orderNo, cursor, limit);
  }
}
