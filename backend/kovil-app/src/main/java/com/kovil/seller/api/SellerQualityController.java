package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.SellerQualityMetrics;
import com.kovil.seller.internal.SellerService;
import com.kovil.shared.security.Actor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Seller's own last-30-day quality metrics (sold-out rate against the 10% limit, IR 판-03). Scoped
 * to the caller; no seller id in the request.
 */
@RestController
@RequestMapping("/v1/seller/quality")
public class SellerQualityController {

  private final SellerService service;

  SellerQualityController(SellerService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + SellerPermissions.PROFILE_READ + "')")
  public SellerQualityMetrics quality(Authentication authentication) {
    return service.qualityMetricsForUser(Actor.from(authentication).userId());
  }
}
