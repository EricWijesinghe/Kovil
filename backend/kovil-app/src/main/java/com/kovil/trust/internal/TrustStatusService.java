package com.kovil.trust.internal;

import com.kovil.trust.api.SanctionKind;
import com.kovil.trust.api.TrustStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-side enforcement checks for catalog, seller and auth. Unknown products fail closed. */
@Service
public class TrustStatusService implements TrustStatus {

  private static final List<SanctionKind> ACCOUNT_BLOCK = List.of(SanctionKind.ACCOUNT_SUSPENSION);
  private static final List<SanctionKind> SELL_BLOCK =
      List.of(SanctionKind.SELLING_SUSPENSION, SanctionKind.ACCOUNT_SUSPENSION);
  private static final List<SanctionKind> LISTING_BLOCK = List.of(SanctionKind.LISTING_REMOVAL);

  private final TrustSanctionRepository sanctions;
  private final TrustSubjects subjects;
  private final Clock clock;

  TrustStatusService(TrustSanctionRepository sanctions, TrustSubjects subjects, Clock clock) {
    this.sanctions = sanctions;
    this.subjects = subjects;
    this.clock = clock;
  }

  @Override
  @Transactional(readOnly = true)
  public boolean accountSuspended(long userId) {
    return sanctions.accountActive(userId, ACCOUNT_BLOCK, clock.instant());
  }

  @Override
  @Transactional(readOnly = true)
  public boolean sellingSuspended(long sellerId) {
    return sanctions.accountActive(sellerId, SELL_BLOCK, clock.instant());
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Instant> exposureBlockedUntil(long sellerId) {
    return sanctions.latestActiveExpiry(sellerId, SanctionKind.EXPOSURE_BLOCK, clock.instant());
  }

  @Override
  @Transactional(readOnly = true)
  public boolean listingRemoved(UUID productPublicId) {
    return subjects
        .product(productPublicId)
        .map(p -> sanctions.productActive(p.id(), LISTING_BLOCK, clock.instant()))
        .orElse(true);
  }
}
