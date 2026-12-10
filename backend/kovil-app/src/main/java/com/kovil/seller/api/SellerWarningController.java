package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.WarningView;
import com.kovil.seller.internal.SellerWarningService;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller's own warning history. Scoped to the caller; no seller id in the request. */
@RestController
@RequestMapping("/v1/seller/warnings")
public class SellerWarningController {

  private final SellerWarningService warnings;
  private final Clock clock;

  SellerWarningController(SellerWarningService warnings, Clock clock) {
    this.warnings = warnings;
    this.clock = clock;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + SellerPermissions.PROFILE_READ + "')")
  public WarningView warnings(Authentication authentication) {
    return warnings.overview(Actor.from(authentication).userId(), clock.instant());
  }
}
