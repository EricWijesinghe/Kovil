package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.loyalty.api.LoyaltyAdminDtos.PolicyView;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PointsAdminServiceTest {

  private static final long MEMBER = 7L;
  private static final long STAFF = 1L;
  private static final UUID MEMBER_ID = UUID.randomUUID();
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

  private final PointsPolicyStore policy = mock(PointsPolicyStore.class);
  private final PointsAdminRepository admin = mock(PointsAdminRepository.class);
  private final LoyaltyLedger ledger = mock(LoyaltyLedger.class);
  private final LoyaltyQueryRepository queries = mock(LoyaltyQueryRepository.class);
  private final PointsAdminService service =
      new PointsAdminService(policy, admin, ledger, queries, CLOCK);

  private static PolicyView view(long minUse, int months) {
    return new PolicyView(minUse, 100L, 500L, 20, 1_000L, 10L, 10, 30, months);
  }

  @Test
  void grantPostsEarnUnderAdminKindAndLogsReason() {
    when(ledger.earn(eq(MEMBER), eq(LoyaltyLedger.EARN_ADMIN), startsWith("admin:"), eq(300L)))
        .thenReturn(true);

    var adjustment = service.grant(MEMBER, 300L, "Survey reward", STAFF);

    assertThat(adjustment.direction()).isEqualTo("GRANT");
    assertThat(adjustment.reason()).isEqualTo("Survey reward");
    verify(admin)
        .insertAdjustment(any(), eq(MEMBER), eq("GRANT"), eq(300L), eq("Survey reward"), eq(STAFF));
  }

  @Test
  void reclaimIsRefusedAboveTheBalanceSoNoOwedAmountIsCreated() {
    when(queries.account(MEMBER))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.Account(200L, "BRONZE")));

    assertThatThrownBy(() -> service.reclaim(MEMBER, 201L, "Fraud", STAFF))
        .isInstanceOf(ApiException.class);
    verify(admin, never()).insertAdjustment(any(), anyLong(), any(), anyLong(), any(), anyLong());
    verify(ledger, never()).reverseEarned(anyLong(), any(), anyLong());
  }

  @Test
  void reclaimWithinBalanceReversesEarnedPoints() {
    when(queries.account(MEMBER))
        .thenReturn(Optional.of(new LoyaltyQueryRepository.Account(200L, "BRONZE")));
    when(ledger.reverseEarned(eq(MEMBER), startsWith("admin:"), eq(150L))).thenReturn(true);

    var adjustment = service.reclaim(MEMBER, 150L, "Duplicate review", STAFF);

    assertThat(adjustment.direction()).isEqualTo("RECLAIM");
    verify(ledger).reverseEarned(eq(MEMBER), startsWith("admin:"), eq(150L));
  }

  @Test
  void invalidPolicyIsRejectedBeforeAnyWrite() {
    assertThatThrownBy(() -> service.updatePolicy(view(500L, 12), STAFF))
        .isInstanceOf(ApiException.class);
    verify(policy, never()).update(any(), anyLong());
  }

  @Test
  void validPolicyUpdateWritesOnceAndReturnsTheNewValues() {
    var updated = service.updatePolicy(view(2_000L, 24), STAFF);

    assertThat(updated.minUsePoints()).isEqualTo(2_000L);
    assertThat(updated.expiryMonths()).isEqualTo(24);
    verify(policy).update(new PointsPolicy(2_000L, 100L, 500L, 20, 1_000L, 10L, 10, 30, 24), STAFF);
  }

  @Test
  void memberHistoryDefaultsToEmptyBronzeAccount() {
    when(queries.account(MEMBER)).thenReturn(Optional.empty());

    var member = service.member(MEMBER_ID, MEMBER, 20);

    assertThat(member.balance()).isZero();
    assertThat(member.tier()).isEqualTo("BRONZE");
  }
}
