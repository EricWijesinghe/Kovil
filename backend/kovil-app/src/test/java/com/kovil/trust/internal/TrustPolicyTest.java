package com.kovil.trust.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import com.kovil.trust.api.SanctionKind;
import com.kovil.trust.api.TrustDtos.SubjectType;
import com.kovil.trust.api.TrustDtos.TakedownStatus;
import com.kovil.trust.api.TrustReason;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TrustPolicyTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

  @Test
  void listingRemovalOnlyAppliesToProducts() {
    assertThatThrownBy(
            () -> TrustPolicy.requireKindFits(SubjectType.USER, SanctionKind.LISTING_REMOVAL))
        .isInstanceOf(ApiException.class);
    TrustPolicy.requireKindFits(SubjectType.PRODUCT, SanctionKind.LISTING_REMOVAL);
  }

  @Test
  void exposureBlockAppliesToUsersOnly() {
    TrustPolicy.requireKindFits(SubjectType.USER, SanctionKind.EXPOSURE_BLOCK);
    assertThatThrownBy(
            () -> TrustPolicy.requireKindFits(SubjectType.PRODUCT, SanctionKind.EXPOSURE_BLOCK))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void exposureBlockExpiresFourteenDaysAfterIssue() {
    assertThat(TrustPolicy.fixedExpiry(SanctionKind.EXPOSURE_BLOCK, NOW))
        .isEqualTo(NOW.plus(Duration.ofDays(14)));
    assertThat(TrustPolicy.fixedExpiry(SanctionKind.ACCOUNT_SUSPENSION, NOW)).isNull();
  }

  @Test
  void accountSuspensionDoesNotApplyToProducts() {
    assertThatThrownBy(
            () -> TrustPolicy.requireKindFits(SubjectType.PRODUCT, SanctionKind.ACCOUNT_SUSPENSION))
        .isInstanceOf(ApiException.class);
    TrustPolicy.requireKindFits(SubjectType.PRODUCT, SanctionKind.WARN);
  }

  @Test
  void expiryMustBeInTheFuture() {
    assertThatThrownBy(() -> TrustPolicy.requireFutureExpiry(NOW, NOW))
        .isInstanceOf(ApiException.class);
    TrustPolicy.requireFutureExpiry(null, NOW);
    TrustPolicy.requireFutureExpiry(NOW.plusSeconds(1), NOW);
  }

  @Test
  void otherReasonNeedsDetail() {
    assertThatThrownBy(() -> TrustPolicy.requireDetailForOther(TrustReason.OTHER, " "))
        .isInstanceOf(ApiException.class);
    TrustPolicy.requireDetailForOther(TrustReason.FRAUD, null);
  }

  @Test
  void removedListingRestoresOnlyAfterWindowOrWithdrawal() {
    Instant after = NOW.minus(Duration.ofSeconds(1));
    assertThat(TrustPolicy.restoreAllowed(TakedownStatus.REMOVED, null, NOW)).isTrue();
    assertThat(TrustPolicy.restoreAllowed(TakedownStatus.COUNTER_NOTICED, after, NOW)).isTrue();
    assertThat(TrustPolicy.restoreAllowed(TakedownStatus.COUNTER_NOTICED, NOW.plusSeconds(1), NOW))
        .isFalse();
    assertThat(TrustPolicy.restoreAllowed(TakedownStatus.RECEIVED, null, NOW)).isFalse();
  }

  @Test
  void counterNoticeWindowIsFourteenDays() {
    assertThat(TrustPolicy.restoreAfter(NOW)).isEqualTo(NOW.plus(Duration.ofDays(14)));
  }

  @Test
  void sanctionsWithoutExpiryStayInForce() {
    assertThat(TrustPolicy.stillInForce(null, NOW)).isTrue();
    assertThat(TrustPolicy.stillInForce(NOW, NOW)).isFalse();
  }
}
