package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.TermsAgreement;
import com.kovil.seller.api.SellerDtos.TermsStatus;
import com.kovil.seller.internal.SellerTermsService;
import com.kovil.shared.security.Actor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Seller terms and fee notice agreement, required before a seller's first login (S-03). */
@RestController
@RequestMapping("/v1/seller/terms")
public class SellerTermsController {

  private final SellerTermsService terms;

  public SellerTermsController(SellerTermsService terms) {
    this.terms = terms;
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public TermsStatus status(Authentication authentication) {
    return terms.status(Actor.from(authentication).userId());
  }

  @PostMapping("/agreements")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("isAuthenticated()")
  public void agree(Authentication authentication, @RequestBody TermsAgreement body) {
    terms.agree(Actor.from(authentication).userId(), body);
  }
}
