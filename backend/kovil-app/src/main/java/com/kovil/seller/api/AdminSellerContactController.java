package com.kovil.seller.api;

import com.kovil.seller.api.SellerStoreDtos.SellerContactView;
import com.kovil.seller.internal.StoreSettingsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Staff call-out to a seller during a missed-reply escalation (A-15). Read-only. */
@RestController
@RequestMapping("/v1/admin/sellers")
public class AdminSellerContactController {

  private final StoreSettingsService settings;

  public AdminSellerContactController(StoreSettingsService settings) {
    this.settings = settings;
  }

  @GetMapping("/{userId}/contact")
  @PreAuthorize("hasAuthority('" + SellerPermissions.KYC_READ + "')")
  public SellerContactView contact(@PathVariable long userId) {
    return new SellerContactView(userId, settings.get(userId).alimtalkPhone());
  }
}
