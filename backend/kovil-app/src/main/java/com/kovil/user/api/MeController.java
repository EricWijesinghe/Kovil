package com.kovil.user.api;

import com.kovil.shared.security.Principals;
import com.kovil.user.api.UserDtos.AccountProfile;
import com.kovil.user.api.UserDtos.LocaleUpdate;
import com.kovil.user.api.UserDtos.Me;
import com.kovil.user.api.UserDtos.MeUpdate;
import com.kovil.user.api.UserDtos.NationalityUpdate;
import com.kovil.user.api.UserDtos.Roles;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Self-service profile. Every method acts on the caller's own account only. */
@RestController
@RequestMapping("/v1/me")
public class MeController {

  private final UserAccounts accounts;

  public MeController(UserAccounts accounts) {
    this.accounts = accounts;
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public Me me(@AuthenticationPrincipal Jwt jwt) {
    UUID id = Principals.publicId(jwt);
    return UserDtos.toMe(accounts.require(id), accounts.nationalityOf(id).orElse(null));
  }

  @PatchMapping
  @PreAuthorize("isAuthenticated()")
  public Me update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MeUpdate body) {
    UUID id = Principals.publicId(jwt);
    return UserDtos.toMe(
        accounts.updateName(id, body.name()), accounts.nationalityOf(id).orElse(null));
  }

  /** Sign-up method and masked phone for the account screen (GET /v1/me/account). */
  @GetMapping("/account")
  @PreAuthorize("isAuthenticated()")
  public AccountProfile account(@AuthenticationPrincipal Jwt jwt) {
    return accounts.accountProfile(Principals.publicId(jwt));
  }

  @PutMapping("/locale")
  @PreAuthorize("isAuthenticated()")
  public Me locale(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody LocaleUpdate body) {
    UUID id = Principals.publicId(jwt);
    return UserDtos.toMe(
        accounts.updateLocale(id, body.locale()), accounts.nationalityOf(id).orElse(null));
  }

  /** Optional and self-service: null or blank clears it. Not asked at signup. */
  @PutMapping("/nationality")
  @PreAuthorize("isAuthenticated()")
  public Me nationality(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NationalityUpdate body) {
    UUID id = Principals.publicId(jwt);
    accounts.updateNationality(id, body.nationality());
    return UserDtos.toMe(accounts.require(id), accounts.nationalityOf(id).orElse(null));
  }

  @GetMapping("/roles")
  @PreAuthorize("isAuthenticated()")
  public Roles roles(@AuthenticationPrincipal Jwt jwt) {
    return new Roles(accounts.require(Principals.publicId(jwt)).roles().stream().sorted().toList());
  }
}
