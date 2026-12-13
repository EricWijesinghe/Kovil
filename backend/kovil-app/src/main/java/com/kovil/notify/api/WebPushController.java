package com.kovil.notify.api;

import com.kovil.notify.api.WebPushDtos.PublicKey;
import com.kovil.notify.api.WebPushDtos.Subscribe;
import com.kovil.notify.api.WebPushDtos.Subscribed;
import com.kovil.notify.internal.WebPushService;
import com.kovil.shared.security.Principals;
import com.kovil.user.api.UserAccounts;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Installed-PWA web push: public VAPID key, and the caller's own subscriptions (C-15, c-pwa-a2hs).
 */
@RestController
public class WebPushController {

  private final UserAccounts accounts;
  private final WebPushService webPush;

  public WebPushController(UserAccounts accounts, WebPushService webPush) {
    this.accounts = accounts;
    this.webPush = webPush;
  }

  @GetMapping("/v1/web-push/key")
  @PreAuthorize("permitAll()")
  public PublicKey key() {
    return new PublicKey(webPush.publicKey().orElse(null));
  }

  @PostMapping("/v1/me/web-push-subscriptions")
  @PreAuthorize("isAuthenticated()")
  @ResponseStatus(HttpStatus.CREATED)
  public Subscribed subscribe(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Subscribe body) {
    long userId = accounts.require(Principals.publicId(jwt)).id();
    return new Subscribed(webPush.subscribe(userId, body));
  }

  @DeleteMapping("/v1/me/web-push-subscriptions/{id}")
  @PreAuthorize("isAuthenticated()")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void revoke(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
    webPush.revoke(accounts.require(Principals.publicId(jwt)).id(), id);
  }
}
