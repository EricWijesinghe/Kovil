package com.kovil.sellerhome.api;

import static com.kovil.order.api.OrderPermissions.SELLER_ORDER_READ;

import com.kovil.sellerhome.internal.SellerDashboardService;
import com.kovil.shared.security.Actor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/seller/dashboard")
public class SellerDashboardController {

  private static final String READ = "hasAuthority('" + SELLER_ORDER_READ + "')";

  private final SellerDashboardService service;

  public SellerDashboardController(SellerDashboardService service) {
    this.service = service;
  }

  @GetMapping("/summary")
  @PreAuthorize(READ)
  public SellerDashboardSummary summary(Authentication authentication) {
    return service.summary(Actor.from(authentication).userId());
  }
}
