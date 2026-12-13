package com.kovil.returns.api;

import static com.kovil.shared.security.Permissions.SELLER_ORDERS_WRITE;

import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.rbac.api.SellerStaffGuards;
import com.kovil.returns.api.ReturnDtos.InspectionRequest;
import com.kovil.returns.api.ReturnDtos.PickupInfoView;
import com.kovil.returns.api.ReturnDtos.PickupRequest;
import com.kovil.returns.api.ReturnDtos.RejectRequest;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.internal.SellerReturnService;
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

  private static final String READ =
      "hasAuthority('" + ReturnPermissions.SELLER_READ + "') or " + SellerStaffGuards.ORDERS;
  private static final String WRITE =
      "hasAuthority('" + ReturnPermissions.SELLER_WRITE + "') or " + SellerStaffGuards.ORDERS;

  private final SellerReturnService service;
  private final SellerAccessGuard guard;

  public SellerReturnsController(SellerReturnService service, SellerAccessGuard guard) {
    this.service = service;
    this.guard = guard;
  }

  @GetMapping
  @PreAuthorize(READ)
  public List<ReturnView> list(
      Authentication authentication,
      @RequestParam(name = "status", required = false) ReturnStatus status) {
    return service.list(guard.actingSeller(authentication, SELLER_ORDERS_WRITE), status);
  }

  @GetMapping("/{id}/pickup-info")
  @PreAuthorize(READ)
  public PickupInfoView pickupInfo(Authentication authentication, @PathVariable("id") UUID id) {
    return service.pickupInfo(guard.actingSeller(authentication, SELLER_ORDERS_WRITE), id);
  }

  @PostMapping("/{id}/approve")
  @PreAuthorize(WRITE)
  public ReturnView approve(Authentication authentication, @PathVariable("id") UUID id) {
    return service.approve(guard.actingSeller(authentication, SELLER_ORDERS_WRITE), id);
  }

  @PostMapping("/{id}/reject")
  @PreAuthorize(WRITE)
  public ReturnView reject(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody RejectRequest request) {
    return service.reject(
        guard.actingSeller(authentication, SELLER_ORDERS_WRITE), id, request.reason());
  }

  @PostMapping("/{id}/pickup")
  @PreAuthorize(WRITE)
  public ReturnView pickup(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody PickupRequest request) {
    return service.schedulePickup(
        guard.actingSeller(authentication, SELLER_ORDERS_WRITE),
        id,
        request.carrier(),
        request.trackingNo());
  }

  @PostMapping("/{id}/receive")
  @PreAuthorize(WRITE)
  public ReturnView receive(Authentication authentication, @PathVariable("id") UUID id) {
    return service.receive(guard.actingSeller(authentication, SELLER_ORDERS_WRITE), id);
  }

  @PostMapping("/{id}/inspection")
  @PreAuthorize(WRITE)
  public ReturnView inspect(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody InspectionRequest request) {
    return service.inspect(guard.actingSeller(authentication, SELLER_ORDERS_WRITE), id, request);
  }
}
