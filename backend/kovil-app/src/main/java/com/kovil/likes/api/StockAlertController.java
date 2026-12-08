package com.kovil.likes.api;

import com.kovil.likes.api.LikesDtos.StockAlertState;
import com.kovil.likes.internal.StockAlertService;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Buyer back-in-stock alert on a product: subscribe, unsubscribe, read state. */
@RestController
@RequestMapping("/v1/me/stock-alerts")
public class StockAlertController {

  private final StockAlertService service;

  public StockAlertController(StockAlertService service) {
    this.service = service;
  }

  @PutMapping("/{productId}")
  @PreAuthorize("hasAuthority('" + LikesPermissions.SOCIAL_WRITE + "')")
  public ResponseEntity<Void> subscribe(
      Authentication authentication, @PathVariable UUID productId) {
    service.subscribe(Actor.from(authentication).userId(), productId);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/{productId}")
  @PreAuthorize("hasAuthority('" + LikesPermissions.SOCIAL_WRITE + "')")
  public ResponseEntity<Void> unsubscribe(
      Authentication authentication, @PathVariable UUID productId) {
    service.unsubscribe(Actor.from(authentication).userId(), productId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{productId}")
  @PreAuthorize("isAuthenticated()")
  public StockAlertState state(Authentication authentication, @PathVariable UUID productId) {
    return service.state(Actor.from(authentication).userId(), productId);
  }
}
