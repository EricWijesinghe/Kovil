package com.kovil.shipping.api;

import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Buyer tracking of their own order's waybills. Foreign order ids are 404. */
@RestController
@RequestMapping("/v1/orders/{orderId}/shipments")
public class ShipmentController {

  private final ShipmentApi shipments;

  public ShipmentController(ShipmentApi shipments) {
    this.shipments = shipments;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + ShippingPermissions.SHIPMENT_READ + "')")
  public List<ShipmentView> list(
      Authentication authentication, @PathVariable("orderId") UUID orderId) {
    return shipments.listForOrder(Actor.from(authentication).userId(), orderId);
  }
}
