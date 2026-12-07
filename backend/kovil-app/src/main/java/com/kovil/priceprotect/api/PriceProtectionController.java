package com.kovil.priceprotect.api;

import com.kovil.priceprotect.api.PriceProtectionDtos.ClaimRequest;
import com.kovil.priceprotect.api.PriceProtectionDtos.ClaimResult;
import com.kovil.priceprotect.internal.PriceProtectionService;
import com.kovil.shared.security.Actor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Buyer claims the price drop on one of their own paid order lines (7-day window). */
@RestController
@RequestMapping("/v1/me/price-protection")
public class PriceProtectionController {

  private static final String PLACE = "hasAuthority('order:place')";

  private final PriceProtectionService service;

  public PriceProtectionController(PriceProtectionService service) {
    this.service = service;
  }

  @PostMapping("/claims")
  @PreAuthorize(PLACE)
  public ResponseEntity<ClaimResult> claim(
      Authentication authentication, @RequestBody ClaimRequest request) {
    long buyer = Actor.from(authentication).userId();
    return ResponseEntity.status(HttpStatus.CREATED).body(service.claim(buyer, request));
  }
}
