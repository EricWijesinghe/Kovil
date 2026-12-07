package com.kovil.referral.api;

import com.kovil.referral.api.ReferralDtos.ClaimRequest;
import com.kovil.referral.api.ReferralDtos.ClaimResult;
import com.kovil.referral.api.ReferralDtos.SummaryView;
import com.kovil.referral.internal.ReferralClaimService;
import com.kovil.referral.internal.ReferralCodeService;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.security.Actor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own referral code and signup claim. Only the caller's data is reachable. */
@RestController
@RequestMapping("/v1/me/referral")
public class ReferralController {

  private static final String USE_AUTHORITY = "hasAuthority('" + ReferralPermissions.USE + "')";
  private static final RateRule CLAIM_RULE =
      new RateRule("referral.claim", 10, Duration.ofMinutes(10));

  private final ReferralCodeService codes;
  private final ReferralClaimService claims;
  private final RateLimiter limiter;

  public ReferralController(
      ReferralCodeService codes, ReferralClaimService claims, RateLimiter limiter) {
    this.codes = codes;
    this.claims = claims;
    this.limiter = limiter;
  }

  @GetMapping
  @PreAuthorize(USE_AUTHORITY)
  public SummaryView summary(Authentication authentication) {
    return codes.summary(Actor.from(authentication).userId());
  }

  @PostMapping("/claim")
  @PreAuthorize(USE_AUTHORITY)
  public ClaimResult claim(
      Authentication authentication,
      HttpServletRequest request,
      @Valid @RequestBody ClaimRequest body) {
    limiter.consume("referral.claim:" + request.getRemoteAddr(), CLAIM_RULE);
    return claims.claim(
        Actor.from(authentication).userId(),
        body.code(),
        request.getRemoteAddr(),
        request.getHeader("X-Device-Id"));
  }
}
