package com.kovil.seller.api;

import com.kovil.seller.api.SellerTermsDtos.TermsConsentDraft;
import com.kovil.seller.api.SellerTermsDtos.TermsConsentView;
import com.kovil.seller.internal.SellerTermsService;
import com.kovil.shared.security.Actor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller terms consent. Any authenticated caller, applicants included: no seller grant needed. */
@RestController
@RequestMapping("/v1/seller/terms/consent")
public class SellerTermsController {

  private final SellerTermsService service;

  public SellerTermsController(SellerTermsService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public TermsConsentView consent(Authentication authentication) {
    return service.get(Actor.from(authentication).userId());
  }

  @PostMapping
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<Void> accept(
      Authentication authentication, @RequestBody TermsConsentDraft draft) {
    service.accept(Actor.from(authentication).userId(), draft);
    return ResponseEntity.noContent().build();
  }
}
