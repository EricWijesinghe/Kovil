package com.kovil.seller.api;

import com.kovil.seller.api.SellerWithdrawalDtos.WithdrawalView;
import com.kovil.seller.internal.SellerWithdrawalService;
import com.kovil.shared.security.Actor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Seller leave-the-platform request (S-35). */
@RestController
@RequestMapping("/v1/seller/withdrawal")
public class SellerWithdrawalController {

  private final SellerWithdrawalService service;

  public SellerWithdrawalController(SellerWithdrawalService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + SellerPermissions.WITHDRAWAL_REQUEST + "')")
  public WithdrawalView status(Authentication authentication) {
    return service.status(Actor.from(authentication).userId());
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + SellerPermissions.WITHDRAWAL_REQUEST + "')")
  public WithdrawalView request(Authentication authentication) {
    return service.request(Actor.from(authentication));
  }
}
