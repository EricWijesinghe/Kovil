package com.kovil.loyalty.api;

import com.kovil.loyalty.api.LoyaltyDtos.AdjustRequest;
import com.kovil.loyalty.api.LoyaltyDtos.AdjustResult;
import com.kovil.loyalty.api.LoyaltyDtos.BalanceView;
import com.kovil.loyalty.api.LoyaltyDtos.HistoryItem;
import com.kovil.loyalty.api.LoyaltyDtos.PointsSummary;
import com.kovil.loyalty.api.LoyaltyDtos.PolicyView;
import com.kovil.loyalty.internal.AdminPointsService;
import com.kovil.loyalty.internal.LoyaltyService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.Limit;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff points console. Reads need points:admin:read; grants and reclaims need points:admin:write.
 */
@RestController
@RequestMapping("/v1/admin/points")
public class AdminPointsController {

  private static final String READ = "hasAuthority('" + LoyaltyPermissions.ADMIN_READ + "')";
  private static final String WRITE = "hasAuthority('" + LoyaltyPermissions.ADMIN_WRITE + "')";

  private final AdminPointsService admin;
  private final LoyaltyService loyalty;

  public AdminPointsController(AdminPointsService admin, LoyaltyService loyalty) {
    this.admin = admin;
    this.loyalty = loyalty;
  }

  @GetMapping("/policy")
  @PreAuthorize(READ)
  public PolicyView policy() {
    return admin.policy();
  }

  @GetMapping("/summary")
  @PreAuthorize(READ)
  public PointsSummary summary() {
    return admin.summary();
  }

  @GetMapping("/members/{userId}/balance")
  @PreAuthorize(READ)
  public BalanceView balance(@PathVariable("userId") long userId) {
    return loyalty.balance(userId);
  }

  @GetMapping("/members/{userId}/history")
  @PreAuthorize(READ)
  public List<HistoryItem> history(
      @PathVariable("userId") long userId,
      @RequestParam(name = "limit", required = false) Integer limit) {
    return loyalty.history(userId, Limit.clamp(limit));
  }

  @PostMapping("/members/{userId}/grants")
  @PreAuthorize(WRITE)
  public AdjustResult grant(
      Authentication authentication,
      @PathVariable("userId") long userId,
      @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
      @Valid @RequestBody AdjustRequest body) {
    return admin.grant(Actor.from(authentication), userId, idempotencyKey, body);
  }

  @PostMapping("/members/{userId}/reclaims")
  @PreAuthorize(WRITE)
  public AdjustResult reclaim(
      Authentication authentication,
      @PathVariable("userId") long userId,
      @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
      @Valid @RequestBody AdjustRequest body) {
    return admin.reclaim(Actor.from(authentication), userId, idempotencyKey, body);
  }
}
