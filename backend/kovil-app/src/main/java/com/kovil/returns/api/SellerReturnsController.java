package com.kovil.returns.api;

import com.kovil.returns.api.ReturnDtos.ExchangeShipmentRequest;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnDtos.PickupInfoView;
import com.kovil.returns.api.ReturnDtos.PickupRequest;
import com.kovil.returns.api.ReturnDtos.RejectRequest;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.internal.ExchangeShipmentService;
import com.kovil.returns.internal.SellerReturnService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Seller side: decide, schedule pickup, receive and inspect returns on own seller orders. */
@RestController
@RequestMapping("/v1/seller/returns")
public class SellerReturnsController {

  private static final String READ = "hasAuthority('" + ReturnPermissions.SELLER_READ + "')";
  private static final String WRITE = "hasAuthority('" + ReturnPermissions.SELLER_WRITE + "')";

  private final SellerReturnService service;
  private final ExchangeShipmentService exchanges;

  public SellerReturnsController(SellerReturnService service, ExchangeShipmentService exchanges) {
    this.service = service;
    this.exchanges = exchanges;
  }

  @GetMapping
  @PreAuthorize(READ)
  public List<ReturnView> list(
      Authentication authentication,
      @RequestParam(name = "status", required = false) ReturnStatus status) {
    return service.list(Actor.from(authentication).userId(), status);
  }

  @GetMapping("/{id}/pickup-info")
  @PreAuthorize(READ)
  public PickupInfoView pickupInfo(Authentication authentication, @PathVariable("id") UUID id) {
    return service.pickupInfo(Actor.from(authentication).userId(), id);
  }

  @PostMapping("/{id}/approve")
  @PreAuthorize(WRITE)
  public ReturnView approve(Authentication authentication, @PathVariable("id") UUID id) {
    return service.approve(Actor.from(authentication).userId(), id);
  }

  @PostMapping("/{id}/reject")
  @PreAuthorize(WRITE)
  public ReturnView reject(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody RejectRequest request) {
    return service.reject(Actor.from(authentication).userId(), id, request.reason());
  }

  @PostMapping("/{id}/pickup")
  @PreAuthorize(WRITE)
  public ReturnView pickup(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody PickupRequest request) {
    return service.schedulePickup(
        Actor.from(authentication).userId(), id, request.carrier(), request.trackingNo());
  }

  @PostMapping("/{id}/receive")
  @PreAuthorize(WRITE)
  public ReturnView receive(Authentication authentication, @PathVariable("id") UUID id) {
    return service.receive(Actor.from(authentication).userId(), id);
  }

  @PostMapping("/{id}/inspection")
  @PreAuthorize(WRITE)
  public ReturnView inspect(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody InspectionRequest request) {
    return service.inspect(Actor.from(authentication).userId(), id, request);
  }

  /** S-29: replacement waybill for an EXCHANGE that passed inspection; notifies the buyer. */
  @PostMapping("/{id}/exchange-shipment")
  @PreAuthorize(WRITE)
  public ReturnView shipExchange(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody ExchangeShipmentRequest request) {
    return exchanges.ship(
        Actor.from(authentication).userId(), id, request.carrierCode(), request.trackingNo());
  }
}
