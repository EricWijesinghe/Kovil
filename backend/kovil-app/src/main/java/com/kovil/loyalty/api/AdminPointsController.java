package com.kovil.loyalty.api;

import com.kovil.loyalty.api.AdminPointsDtos.ManualPointsRequest;
import com.kovil.loyalty.api.AdminPointsDtos.MemberPoints;
import com.kovil.loyalty.api.AdminPointsDtos.PointPolicyRequest;
import com.kovil.loyalty.api.AdminPointsDtos.PointPolicyView;
import com.kovil.loyalty.api.AdminPointsDtos.PointsTotals;
import com.kovil.loyalty.internal.PointsAdminService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Points administration (A-12, A-13). ADMIN only; every change is an audited admin action. */
@RestController
@RequestMapping("/v1/admin/points")
public class AdminPointsController {

  private static final String MANAGE = "hasAuthority('" + LoyaltyPermissions.ADMIN + "')";

  private final PointsAdminService points;

  public AdminPointsController(PointsAdminService points) {
    this.points = points;
  }

  @GetMapping("/policy")
  @PreAuthorize(MANAGE)
  public PointPolicyView policy() {
    return points.policy();
  }

  @PutMapping("/policy")
  @PreAuthorize(MANAGE)
  public PointPolicyView changePolicy(
      Authentication authentication, @Valid @RequestBody PointPolicyRequest request) {
    return points.changePolicy(Actor.from(authentication).userId(), request);
  }

  @GetMapping("/totals")
  @PreAuthorize(MANAGE)
  public PointsTotals totals() {
    return points.totals();
  }

  @GetMapping("/members/{userId}")
  @PreAuthorize(MANAGE)
  public MemberPoints member(@PathVariable long userId) {
    return points.member(userId);
  }

  @PostMapping("/members/{userId}/grant")
  @PreAuthorize(MANAGE)
  public MemberPoints grant(
      Authentication authentication,
      @PathVariable long userId,
      @Valid @RequestBody ManualPointsRequest request) {
    return points.grant(Actor.from(authentication).userId(), userId, request);
  }

  @PostMapping("/members/{userId}/reclaim")
  @PreAuthorize(MANAGE)
  public MemberPoints reclaim(
      Authentication authentication,
      @PathVariable long userId,
      @Valid @RequestBody ManualPointsRequest request) {
    return points.reclaim(Actor.from(authentication).userId(), userId, request);
  }
}
