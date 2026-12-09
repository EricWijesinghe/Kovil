package com.kovil.seller.internal;

import com.kovil.chat.api.ChatEvents.ResponseDelayed;
import com.kovil.seller.api.SellerEvents.WarningIssued;
import com.kovil.seller.api.SellerPenaltyDtos.PenaltyView;
import com.kovil.seller.api.SellerPenaltyDtos.WarningView;
import com.kovil.seller.internal.SellerPenaltyRepository.SoldOutCount;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seller warnings (S-31). A warning is written per breach. At three cumulative warnings an
 * EXPOSURE_BLOCK row limits exposure of products listed during the block for 14 days.
 */
@Service
public class SellerPenaltyService {

  static final int HISTORY_LIMIT = 50;
  static final Duration SOLD_OUT_WINDOW = Duration.ofDays(30);

  private final SellerPenaltyRepository repo;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  SellerPenaltyService(
      SellerPenaltyRepository repo, ApplicationEventPublisher events, Clock clock) {
    this.repo = repo;
    this.events = events;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public PenaltyView penalties(long sellerId) {
    Instant now = clock.instant();
    List<WarningView> warnings = repo.warnings(sellerId, HISTORY_LIMIT);
    return new PenaltyView(
        warnings, (int) repo.countWarnings(sellerId), repo.activeExposureBlockUntil(sellerId, now));
  }

  /** Response-delay breach from chat: one warning per breached reply clock. */
  @ApplicationModuleListener
  void onResponseDelayed(ResponseDelayed event) {
    issue(event.sellerId(), SellerPenaltyRepository.RESPONSE_DELAY, clock.instant());
  }

  /**
   * Daily sweep. A seller above the sold-out rate gets one SOLD_OUT_WARNING per window. Returns the
   * number of warnings written.
   */
  @Transactional
  public int sweepSoldOut(Instant now) {
    int written = 0;
    for (SoldOutCount count : repo.soldOutCounts(now.minus(SOLD_OUT_WINDOW))) {
      if (SellerPenaltyPolicy.soldOutRateExceeded(count.soldOut(), count.orders())
          && !repo.hasWarningSince(
              count.sellerId(), SellerPenaltyRepository.SOLD_OUT, now.minus(SOLD_OUT_WINDOW))) {
        issue(count.sellerId(), SellerPenaltyRepository.SOLD_OUT, now);
        written++;
      }
    }
    return written;
  }

  /** Writes the warning, opens an exposure block at the threshold, then tells listeners. */
  @Transactional
  void issue(long sellerId, String kind, Instant now) {
    repo.insertWarning(sellerId, kind, now);
    long cumulative = repo.countWarnings(sellerId);
    boolean blockedAlready = repo.activeExposureBlockUntil(sellerId, now) != null;
    if (SellerPenaltyPolicy.exposureBlockDue(cumulative) && !blockedAlready) {
      repo.insertExposureBlock(sellerId, now, SellerPenaltyPolicy.exposureBlockedUntil(now));
    }
    events.publishEvent(new WarningIssued(sellerId, (int) cumulative));
  }
}
