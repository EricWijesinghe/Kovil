package com.kovil.penalties.api;

import com.kovil.shared.security.Actor;
import java.time.Instant;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller's own warnings and exposure restriction (drives the Today banner and notices). */
@RestController
@RequestMapping("/v1/seller/penalties")
public class PenaltyController {

  private final PenaltyApi penalties;

  public PenaltyController(PenaltyApi penalties) {
    this.penalties = penalties;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + PenaltyPermissions.READ + "')")
  public PenaltyDtos.StatusView status(Authentication authentication) {
    return penalties.status(Actor.from(authentication).userId(), Instant.now());
  }
}
