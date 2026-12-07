package com.kovil.notify.api;

import com.kovil.notify.api.PushTokenDtos.Registered;
import com.kovil.notify.api.PushTokenDtos.Registration;
import com.kovil.notify.internal.PushTokenService;
import com.kovil.shared.security.Principals;
import com.kovil.user.api.UserAccounts;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Expo push token registry for the caller's own installs. Called on login and logout. */
@RestController
@RequestMapping("/v1/me/push-tokens")
public class PushTokenController {

  private final UserAccounts accounts;
  private final PushTokenService tokens;

  public PushTokenController(UserAccounts accounts, PushTokenService tokens) {
    this.accounts = accounts;
    this.tokens = tokens;
  }

  @PostMapping
  @PreAuthorize("isAuthenticated()")
  @ResponseStatus(HttpStatus.CREATED)
  public Registered register(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Registration body) {
    long userId = accounts.require(Principals.publicId(jwt)).id();
    return new Registered(tokens.register(userId, body));
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("isAuthenticated()")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void revoke(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
    tokens.revoke(accounts.require(Principals.publicId(jwt)).id(), id);
  }
}
