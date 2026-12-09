package com.kovil.loyalty.api;

import com.kovil.loyalty.api.LoyaltyAdminDtos.Adjustment;
import com.kovil.loyalty.api.LoyaltyAdminDtos.AdjustmentRequest;
import com.kovil.loyalty.api.LoyaltyAdminDtos.MemberPoints;
import com.kovil.loyalty.api.LoyaltyAdminDtos.PolicyView;
import com.kovil.loyalty.api.LoyaltyAdminDtos.Totals;
import com.kovil.loyalty.internal.PointsAdminService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.Limit;
import com.kovil.user.api.UserAccounts;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff points menu: policy, totals, per-member history, manual grant and reclaim. Audited rows.
 */
@RestController
@RequestMapping("/v1/admin/points")
public class AdminPointsController {

  private static final String READ = "hasAuthority('" + LoyaltyPermissions.ADMIN_READ + "')";
  private static final String WRITE = "hasAuthority('" + LoyaltyPermissions.ADMIN_WRITE + "')";

  private final PointsAdminService points;
  private final UserAccounts accounts;

  public AdminPointsController(PointsAdminService points, UserAccounts accounts) {
    this.points = points;
    this.accounts = accounts;
  }

  @GetMapping("/policy")
  @PreAuthorize(READ)
  public PolicyView policy() {
    return points.policy();
  }

  @PutMapping("/policy")
  @PreAuthorize(WRITE)
  public PolicyView updatePolicy(Authentication authentication, @RequestBody PolicyView body) {
    return points.updatePolicy(body, Actor.from(authentication).userId());
  }

  @GetMapping("/totals")
  @PreAuthorize(READ)
  public Totals totals() {
    return points.totals();
  }

  @GetMapping("/members/{memberId}")
  @PreAuthorize(READ)
  public MemberPoints member(
      @PathVariable UUID memberId, @RequestParam(name = "limit", required = false) Integer limit) {
    long userId = accounts.require(memberId).id();
    return points.member(memberId, userId, Limit.clamp(limit));
  }

  @PostMapping("/members/{memberId}/grants")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(WRITE)
  public Adjustment grant(
      Authentication authentication,
      @PathVariable UUID memberId,
      @Valid @RequestBody AdjustmentRequest body) {
    long userId = accounts.require(memberId).id();
    return points.grant(userId, body.points(), body.reason(), Actor.from(authentication).userId());
  }

  @PostMapping("/members/{memberId}/reclaims")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(WRITE)
  public Adjustment reclaim(
      Authentication authentication,
      @PathVariable UUID memberId,
      @Valid @RequestBody AdjustmentRequest body) {
    long userId = accounts.require(memberId).id();
    return points.reclaim(
        userId, body.points(), body.reason(), Actor.from(authentication).userId());
  }
}
