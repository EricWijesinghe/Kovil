package com.kovil.seller.api;

import com.kovil.seller.api.SellerWithdrawalDtos.WithdrawalView;
import com.kovil.seller.internal.SellerWithdrawalService;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin processing of a seller leave request (S-35): completes it and delists products. */
@RestController
@RequestMapping("/v1/admin/seller-withdrawals")
public class SellerWithdrawalAdminController {

  private final SellerWithdrawalService service;

  public SellerWithdrawalAdminController(SellerWithdrawalService service) {
    this.service = service;
  }

  @PostMapping("/{id}/complete")
  @PreAuthorize("hasAuthority('" + SellerPermissions.WITHDRAWAL_PROCESS + "')")
  public WithdrawalView complete(Authentication authentication, @PathVariable UUID id) {
    return service.complete(id, Actor.from(authentication));
  }
}
