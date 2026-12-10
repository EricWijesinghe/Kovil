package com.kovil.loyalty.api;

import com.kovil.loyalty.api.LoyaltyDtos.BalanceView;
import com.kovil.loyalty.api.LoyaltyDtos.CheckinView;
import com.kovil.loyalty.api.LoyaltyDtos.HistoryItem;
import com.kovil.loyalty.api.LoyaltyDtos.PointsPolicy;
import com.kovil.loyalty.internal.CheckinService;
import com.kovil.loyalty.internal.LoyaltyService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.Limit;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own points only: every query is scoped to the authenticated user. */
@RestController
@RequestMapping("/v1/points")
public class PointsController {

  private static final String READ_AUTHORITY = "hasAuthority('" + LoyaltyPermissions.READ + "')";
  private static final String CHECKIN_AUTHORITY =
      "hasAuthority('" + LoyaltyPermissions.CHECKIN + "')";

  private final LoyaltyService loyalty;
  private final CheckinService checkins;

  public PointsController(LoyaltyService loyalty, CheckinService checkins) {
    this.loyalty = loyalty;
    this.checkins = checkins;
  }

  @GetMapping("/balance")
  @PreAuthorize(READ_AUTHORITY)
  public BalanceView balance(Authentication authentication) {
    return loyalty.balance(Actor.from(authentication).userId());
  }

  @GetMapping("/policy")
  @PreAuthorize(READ_AUTHORITY)
  public PointsPolicy policy() {
    return loyalty.policy();
  }

  @GetMapping("/history")
  @PreAuthorize(READ_AUTHORITY)
  public List<HistoryItem> history(
      Authentication authentication,
      @RequestParam(name = "limit", required = false) Integer limit) {
    return loyalty.history(Actor.from(authentication).userId(), Limit.clamp(limit));
  }

  @PostMapping("/check-ins")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(CHECKIN_AUTHORITY)
  public CheckinView checkIn(Authentication authentication) {
    return checkins.checkIn(Actor.from(authentication).userId());
  }
}
