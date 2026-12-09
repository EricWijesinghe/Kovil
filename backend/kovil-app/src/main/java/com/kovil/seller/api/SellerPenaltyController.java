package com.kovil.seller.api;

import com.kovil.seller.api.SellerPenaltyDtos.PenaltyView;
import com.kovil.seller.internal.SellerPenaltyService;
import com.kovil.shared.security.Actor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own warnings and exposure limit (S-31). */
@RestController
@RequestMapping("/v1/seller/penalties")
public class SellerPenaltyController {

  private final SellerPenaltyService service;

  public SellerPenaltyController(SellerPenaltyService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + SellerPermissions.PENALTY_READ + "')")
  public PenaltyView penalties(Authentication authentication) {
    return service.penalties(Actor.from(authentication).userId());
  }
}
