package com.kovil.seller.internal;

import static com.kovil.seller.internal.SellerPenaltyPolicy.SOLD_OUT_WINDOW;

import com.kovil.seller.api.SellerNoticeDtos.NoticeView;
import com.kovil.seller.api.SellerNoticeDtos.PenaltyEntry;
import com.kovil.seller.api.SellerNoticeDtos.PenaltyStatus;
import com.kovil.seller.api.SellerPenaltyEvents.SellerCommissionNoticed;
import com.kovil.seller.api.SellerPenaltyEvents.SellerWarningIssued;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sold-out warnings (spec 2.13, S-31): a daily sweep warns sellers whose sold-out cancels exceed
 * the rate in the 30-day window, and 3 warnings start a 14-day new-product exposure block.
 */
@Service
public class SellerPenaltyService {

  static final String SOLD_OUT_WARNING = "SOLD_OUT_WARNING";
  static final String EXPOSURE_BLOCK = "EXPOSURE_BLOCK";
  static final String COMMISSION_CHANGE = "COMMISSION_CHANGE";
  static final int HISTORY_LIMIT = 50;
  static final int NOTICE_LIMIT = 50;

  private final SellerPenaltyRepository repo;
  private final ApplicationEventPublisher events;

  SellerPenaltyService(SellerPenaltyRepository repo, ApplicationEventPublisher events) {
    this.repo = repo;
    this.events = events;
  }

  /** Daily sweep. Returns how many warnings were issued. One warning per seller per window. */
  @Transactional
  public int evaluate(Instant now) {
    Instant windowStart = now.minus(SOLD_OUT_WINDOW);
    int issued = 0;
    for (SellerPenaltyRepository.SoldOutRate rate : repo.soldOutRates(windowStart)) {
      boolean breached = SellerPenaltyPolicy.soldOutRateExceeded(rate.soldOut(), rate.orders());
      if (breached && !repo.warnedSince(rate.sellerId(), windowStart)) {
        recordWarning(rate.sellerId(), now);
        issued++;
      }
    }
    return issued;
  }

  private void recordWarning(long sellerId, Instant now) {
    repo.insertPenalty(sellerId, SOLD_OUT_WARNING, now, null);
    Instant lastBlock = repo.lastBlockAt(sellerId).orElse(Instant.EPOCH);
    long warnings = repo.countWarningsSince(sellerId, lastBlock);
    if (SellerPenaltyPolicy.exposureBlockDue(warnings) && !repo.blockActive(sellerId, now)) {
      repo.insertPenalty(
          sellerId, EXPOSURE_BLOCK, now, SellerPenaltyPolicy.exposureBlockedUntil(now));
    }
    events.publishEvent(new SellerWarningIssued(sellerId, warnings, now));
  }

  @Transactional(readOnly = true)
  public PenaltyStatus status(long sellerId, Instant now) {
    Instant lastBlock = repo.lastBlockAt(sellerId).orElse(Instant.EPOCH);
    List<PenaltyEntry> history = repo.history(sellerId, HISTORY_LIMIT);
    Instant blockedUntil =
        history.stream()
            .filter(e -> EXPOSURE_BLOCK.equals(e.kind()) && e.expiresAt().isAfter(now))
            .map(PenaltyEntry::expiresAt)
            .findFirst()
            .orElse(null);
    return new PenaltyStatus(
        (int) repo.countWarningsSince(sellerId, lastBlock),
        SellerPenaltyPolicy.WARNINGS_BEFORE_EXPOSURE_BLOCK,
        blockedUntil,
        history);
  }

  @Transactional(readOnly = true)
  public List<NoticeView> notices() {
    return repo.notices(NOTICE_LIMIT);
  }

  /** Commission increase notice. Rejects effective dates less than 30 days out. */
  @Transactional
  public NoticeView publishCommission(BigDecimal ratePercent, Instant effectiveAt, Instant now) {
    if (!SellerPenaltyPolicy.commissionNoticeLeadMet(now, effectiveAt)) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "Commission changes must take effect at least 30 days after the notice");
    }
    UUID id = Ids.newUuidV7();
    repo.insertNotice(id, COMMISSION_CHANGE, ratePercent, effectiveAt);
    List<Long> sellers = repo.sellerIds();
    events.publishEvent(new SellerCommissionNoticed(id, ratePercent, effectiveAt, sellers));
    return new NoticeView(id, COMMISSION_CHANGE, ratePercent, effectiveAt, now);
  }
}
