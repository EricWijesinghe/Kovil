package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.TermsAgreement;
import com.kovil.seller.api.SellerDtos.TermsStatus;
import com.kovil.seller.internal.SellerService;
import com.kovil.shared.security.Actor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller terms the approved seller accepts before the seller center opens (S-03). */
@RestController
@RequestMapping("/v1/seller/terms")
public class SellerTermsController {

  private static final String PROFILE_READ =
      "hasAuthority('" + SellerPermissions.PROFILE_READ + "')";

  private final SellerService service;

  public SellerTermsController(SellerService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(PROFILE_READ)
  public TermsStatus status(Authentication authentication) {
    return service.termsStatus(Actor.from(authentication).userId());
  }

  @PostMapping("/agreement")
  @PreAuthorize(PROFILE_READ)
  public TermsStatus agree(Authentication authentication, @RequestBody TermsAgreement body) {
    return service.agreeTerms(Actor.from(authentication).userId(), body);
  }
}
