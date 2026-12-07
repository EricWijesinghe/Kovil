package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.ProfileView;
import com.kovil.seller.internal.SellerService;
import com.kovil.shared.security.Actor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller's own profile. Identifiers are masked in the response. */
@RestController
@RequestMapping("/v1/seller/profile")
public class SellerProfileController {

  private final SellerService service;

  public SellerProfileController(SellerService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + SellerPermissions.PROFILE_READ + "')")
  public ProfileView profile(Authentication authentication) {
    return service.profile(Actor.from(authentication).userId());
  }
}
