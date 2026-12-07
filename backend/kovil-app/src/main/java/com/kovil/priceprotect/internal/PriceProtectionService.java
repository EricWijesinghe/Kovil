package com.kovil.priceprotect.internal;

import com.kovil.priceprotect.api.PriceProtectionDtos.ClaimRequest;
import com.kovil.priceprotect.api.PriceProtectionDtos.ClaimResult;
import com.kovil.priceprotect.api.PriceProtectionEvents;
import com.kovil.settlement.api.SettlementInbound;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Claims the price gap on one paid order line. One claim per line, capped per buyer per month. */
@Service
public class PriceProtectionService {

  static final String ALREADY_CLAIMED = "PRICE_PROTECTION_ALREADY_CLAIMED";
  static final String NO_PRICE_DROP = "PRICE_PROTECTION_NO_DROP";
  static final String MONTHLY_CAP_REACHED = "PRICE_PROTECTION_CAP_REACHED";

  private final PriceProtectionRepository repo;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  PriceProtectionService(
      PriceProtectionRepository repo, ApplicationEventPublisher events, Clock clock) {
    this.repo = repo;
    this.events = events;
    this.clock = clock;
  }

  @Transactional
  public ClaimResult claim(long buyerId, ClaimRequest request) {
    if (request == null || request.orderLineId() == null) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, "orderLineId is required");
    }
    Instant now = Instant.now(clock);
    repo.lockBuyer(buyerId);
    ClaimableLine line =
        repo.findClaimable(buyerId, request.orderLineId(), PriceProtectionPolicy.windowStart(now))
            .orElseThrow(() -> notEligible());
    if (line.claimed()) {
      throw new ApiException(HttpStatus.CONFLICT, ALREADY_CLAIMED, "line already claimed");
    }
    if (!PriceProtectionPolicy.isDrop(line.paidUnitPrice(), line.currentUnitPrice())) {
      throw new ApiException(HttpStatus.CONFLICT, NO_PRICE_DROP, "price has not dropped");
    }
    long used = repo.creditUsedSince(buyerId, PriceProtectionPolicy.monthStart(now));
    long credit =
        PriceProtectionPolicy.creditFor(
            line.paidUnitPrice(), line.currentUnitPrice(), line.qty(), used);
    if (credit <= 0) {
      throw new ApiException(HttpStatus.CONFLICT, MONTHLY_CAP_REACHED, "monthly cap reached");
    }
    UUID claimId = Ids.newUuidV7();
    if (!repo.insertClaim(
        claimId, buyerId, line.lineId(), line.paidUnitPrice(), line.currentUnitPrice(), credit)) {
      throw new ApiException(HttpStatus.CONFLICT, ALREADY_CLAIMED, "line already claimed");
    }
    events.publishEvent(new PriceProtectionEvents.Claimed(claimId, buyerId, credit));
    events.publishEvent(new SettlementInbound.MarketingExpense(claimId, credit));
    return new ClaimResult(line.lineId(), credit, line.paidUnitPrice(), line.currentUnitPrice());
  }

  private static ApiException notEligible() {
    return new ApiException(
        HttpStatus.NOT_FOUND,
        ErrorCode.NOT_FOUND,
        "order line is not eligible for price protection");
  }
}
