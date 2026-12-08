package com.kovil.auth.api;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.ClientInfo;
import com.kovil.auth.internal.StepUpService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Principals;
import com.kovil.user.api.UserAccounts;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Step-up re-auth for critical writes. TOTP when enrolled, else an OTP to the caller's own contact.
 * Returns a 5 min token; the caller retries with it.
 */
@RestController
@RequestMapping("/v1/auth")
public class StepUpController {

  private final StepUpService stepUp;
  private final UserAccounts accounts;

  public StepUpController(StepUpService stepUp, UserAccounts accounts) {
    this.stepUp = stepUp;
    this.accounts = accounts;
  }

  @PostMapping("/step-up")
  @PreAuthorize("isAuthenticated()")
  public AuthDtos.StepUpToken issue(
      @AuthenticationPrincipal Jwt jwt,
      Authentication authentication,
      @Valid @RequestBody AuthDtos.StepUpRequest body) {
    Actor caller = caller(jwt, authentication);
    return stepUp.issue(caller, body.code(), body.channel());
  }

  /** Sends a step-up OTP to the caller's own email or phone (accounts without TOTP only). */
  @PostMapping("/step-up/otp")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @PreAuthorize("isAuthenticated()")
  public void sendOtp(
      @AuthenticationPrincipal Jwt jwt,
      Authentication authentication,
      @Valid @RequestBody AuthDtos.StepUpOtpRequest body,
      HttpServletRequest request) {
    Actor caller = caller(jwt, authentication);
    stepUp.sendOtp(caller, body.channel(), ClientInfo.from(request));
  }

  /** Roles come from the token's authorities so FINANCE-only rules apply to this caller. */
  private Actor caller(Jwt jwt, Authentication authentication) {
    return new Actor(accounts.require(Principals.publicId(jwt)).id(), Actor.rolesOf(authentication));
  }
}
