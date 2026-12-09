package com.kovil.seller.api;

import com.kovil.seller.api.SellerStoreDtos.DelistingDraft;
import com.kovil.seller.api.SellerStoreDtos.DelistingRequestView;
import com.kovil.seller.api.SellerStoreDtos.StoreSettingsDraft;
import com.kovil.seller.api.SellerStoreDtos.StoreSettingsView;
import com.kovil.seller.internal.StoreSettingsService;
import com.kovil.shared.security.Actor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller's own store settings (S-05) and delisting request (#245, #343). */
@RestController
@RequestMapping("/v1/seller")
public class StoreSettingsController {

  private final StoreSettingsService service;

  public StoreSettingsController(StoreSettingsService service) {
    this.service = service;
  }

  @GetMapping("/store")
  @PreAuthorize("hasAuthority('" + SellerPermissions.STORE_READ + "')")
  public StoreSettingsView store(Authentication authentication) {
    return service.get(Actor.from(authentication).userId());
  }

  @PutMapping("/store")
  @PreAuthorize("hasAuthority('" + SellerPermissions.STORE_MANAGE + "')")
  public StoreSettingsView updateStore(
      Authentication authentication, @RequestBody StoreSettingsDraft draft) {
    return service.update(Actor.from(authentication).userId(), draft);
  }

  @PostMapping("/delisting-requests")
  @PreAuthorize("hasAuthority('" + SellerPermissions.STORE_MANAGE + "')")
  public ResponseEntity<DelistingRequestView> requestDelisting(
      Authentication authentication, @RequestBody(required = false) DelistingDraft draft) {
    DelistingRequestView view =
        service.requestDelisting(Actor.from(authentication).userId(), draft);
    return ResponseEntity.status(HttpStatus.CREATED).body(view);
  }
}
