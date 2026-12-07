package com.kovil.seller.api;

import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import com.kovil.seller.api.SellerDtos.ApplicationView;
import com.kovil.seller.internal.SellerService;
import com.kovil.shared.security.Actor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Customer side of the SELLER grant. The grant itself is applied by rbac on SellerApproved. */
@RestController
@RequestMapping("/v1/seller-applications")
public class SellerApplicationController {

  private final SellerService service;

  public SellerApplicationController(SellerService service) {
    this.service = service;
  }

  @PostMapping
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<ApplicationView> apply(
      Authentication authentication, @RequestBody ApplicationDraft draft) {
    ApplicationView view = service.apply(Actor.from(authentication).userId(), draft);
    return ResponseEntity.status(HttpStatus.CREATED).body(view);
  }

  @GetMapping("/me")
  @PreAuthorize("isAuthenticated()")
  public ApplicationView mine(Authentication authentication) {
    return service.myApplication(Actor.from(authentication).userId());
  }
}
