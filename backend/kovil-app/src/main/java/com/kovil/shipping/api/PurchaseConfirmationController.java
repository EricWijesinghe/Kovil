package com.kovil.shipping.api;

import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Buyer 구매확정 button. Foreign order ids are 404; the auto run uses the same path. */
@RestController
@RequestMapping("/v1/orders/{orderId}/confirm")
public class PurchaseConfirmationController {

  private final ShipmentApi shipments;

  public PurchaseConfirmationController(ShipmentApi shipments) {
    this.shipments = shipments;
  }

  @PostMapping
  @PreAuthorize("hasAuthority('" + ShippingPermissions.PURCHASE_CONFIRM + "')")
  public PurchaseConfirmation confirm(
      Authentication authentication, @PathVariable("orderId") UUID orderId) {
    return shipments.confirmPurchase(Actor.from(authentication).userId(), orderId);
  }
}
