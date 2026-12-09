package com.kovil.user.api;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Principals;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.user.api.UserDtos.LocaleUpdate;
import com.kovil.user.api.UserDtos.Me;
import com.kovil.user.api.UserDtos.MeUpdate;
import com.kovil.user.api.UserDtos.PhoneUpdate;
import com.kovil.user.api.UserDtos.Profile;
import com.kovil.user.api.UserDtos.Roles;
import jakarta.validation.Valid;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Self-service profile. Every method acts on the caller's own account only. */
@RestController
@RequestMapping("/v1/me")
public class MeController {

  private final UserAccounts accounts;
  private final StepUpVerifier stepUp;

  public MeController(UserAccounts accounts, StepUpVerifier stepUp) {
    this.accounts = accounts;
    this.stepUp = stepUp;
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public Me me(@AuthenticationPrincipal Jwt jwt) {
    return UserDtos.toMe(accounts.require(Principals.publicId(jwt)));
  }

  @PatchMapping
  @PreAuthorize("isAuthenticated()")
  public Me update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MeUpdate body) {
    return UserDtos.toMe(accounts.updateName(Principals.publicId(jwt), body.name()));
  }

  @GetMapping("/profile")
  @PreAuthorize("isAuthenticated()")
  public Profile profile(@AuthenticationPrincipal Jwt jwt) {
    return accounts.profile(Principals.publicId(jwt));
  }

  /** Needs a fresh step-up token (X-Step-Up-Token): the phone is the OTP login identifier. */
  @PutMapping("/phone")
  @PreAuthorize("isAuthenticated()")
  public Profile changePhone(
      @AuthenticationPrincipal Jwt jwt,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @Valid @RequestBody PhoneUpdate body) {
    UUID publicId = Principals.publicId(jwt);
    long userId = accounts.require(publicId).id();
    if (!stepUp.consume(new Actor(userId, Set.of()), stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED, ProblemException.STEP_UP_REQUIRED, "step-up required");
    }
    return accounts.changePhone(publicId, body.phone());
  }

  @PutMapping("/locale")
  @PreAuthorize("isAuthenticated()")
  public Me locale(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody LocaleUpdate body) {
    return UserDtos.toMe(accounts.updateLocale(Principals.publicId(jwt), body.locale()));
  }

  @GetMapping("/roles")
  @PreAuthorize("isAuthenticated()")
  public Roles roles(@AuthenticationPrincipal Jwt jwt) {
    return new Roles(accounts.require(Principals.publicId(jwt)).roles().stream().sorted().toList());
  }
}
