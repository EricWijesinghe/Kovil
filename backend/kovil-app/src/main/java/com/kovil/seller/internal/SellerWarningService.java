package com.kovil.seller.internal;

import com.kovil.seller.api.SellerDtos.WarningView;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seller warning overview: cumulative warnings against the 3-warning rule, and the 14-day block.
 */
@Service
public class SellerWarningService {

  static final int HISTORY_LIMIT = 50;

  private final SellerWarningRepository repository;

  SellerWarningService(SellerWarningRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public WarningView overview(long sellerUserId, Instant now) {
    return new WarningView(
        repository.warningCount(sellerUserId),
        SellerPenaltyPolicy.WARNINGS_BEFORE_EXPOSURE_BLOCK,
        (int) SellerPenaltyPolicy.EXPOSURE_BLOCK_WINDOW.toDays(),
        repository.exposureBlockedUntil(sellerUserId, now),
        repository.history(sellerUserId, HISTORY_LIMIT));
  }
}
