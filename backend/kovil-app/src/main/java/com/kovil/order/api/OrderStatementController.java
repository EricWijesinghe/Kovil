package com.kovil.order.api;

import com.kovil.order.internal.OrderService;
import com.kovil.order.internal.OrderStatementRenderer;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Buyer 거래명세서 for one of their orders, as an HTML page. Foreign order ids are 404. */
@RestController
@RequestMapping("/v1/orders/{orderId}/statement")
public class OrderStatementController {

  private static final String PLACE = "hasAuthority('" + OrderPermissions.ORDER_PLACE + "')";

  private final OrderService orders;

  public OrderStatementController(OrderService orders) {
    this.orders = orders;
  }

  @GetMapping(produces = MediaType.TEXT_HTML_VALUE)
  @PreAuthorize(PLACE)
  public String statement(Authentication authentication, @PathVariable("orderId") UUID orderId) {
    return OrderStatementRenderer.render(orders.get(Actor.from(authentication).userId(), orderId));
  }
}
