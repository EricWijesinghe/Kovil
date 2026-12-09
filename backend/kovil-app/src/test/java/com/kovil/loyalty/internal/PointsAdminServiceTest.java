package com.kovil.loyalty.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.loyalty.api.AdminPointsDtos.ManualPointsRequest;
import com.kovil.loyalty.api.AdminPointsDtos.PointsTotals;
import com.kovil.loyalty.internal.PointsAdminRepository.Account;
import com.kovil.loyalty.internal.PointsAdminRepository.KindTotal;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PointsAdminServiceTest {

  private static final long USER = 42L;
  private static final long ADMIN = 1L;
  private static final Instant NOW = Instant.parse("2026-12-08T06:40:00Z");

  private final PointsAdminRepository repo = mock(PointsAdminRepository.class);
  private final LoyaltyLedgerRepository ledgerRepo = mock(LoyaltyLedgerRepository.class);
  private final LoyaltyLedger ledger = mock(LoyaltyLedger.class);

  private PointsAdminService service() {
    return new PointsAdminService(
        repo, ledgerRepo, ledger, Clock.fixed(NOW, java.time.ZoneOffset.UTC));
  }

  private static ManualPointsRequest request(UUID id, long points, String reason) {
    return new ManualPointsRequest(id, points, reason);
  }

  @Test
  void totalsSplitIssuedUsedAndGoneByKind() {
    PointsTotals totals =
        PointsAdminService.totals(
            YearMonth.of(2026, 12),
            List.of(
                new KindTotal("EARN_REVIEW", 500L),
                new KindTotal("EARN_ADMIN", 200L),
                new KindTotal("SPEND_CHECKOUT", 300L),
                new KindTotal("EXPIRE", 40L),
                new KindTotal("REVERSE_EARN", 60L),
                new KindTotal("RESTORE_SPEND", 99L)));

    assertThat(totals).isEqualTo(new PointsTotals("2026-12", 700L, 300L, 100L));
  }

  @Test
  void monthStartIsKstMidnightOnTheFirst() {
    assertThat(PointsAdminService.monthStart(NOW)).isEqualTo(Instant.parse("2026-11-30T15:00:00Z"));
  }

  @Test
  void grantPostsAnAdminEarnKeyedByRequestId() {
    UUID requestId = UUID.randomUUID();
    when(repo.userExists(USER)).thenReturn(true);
    when(repo.insertAction(requestId, USER, "GRANT", 1_000L, "Goodwill", ADMIN)).thenReturn(true);
    when(repo.account(USER)).thenReturn(new Account(1_000L, 0L));

    service().grant(ADMIN, USER, request(requestId, 1_000L, " Goodwill "));

    verify(ledger).earn(USER, LoyaltyLedger.EARN_ADMIN, "admin:" + requestId, 1_000L);
  }

  @Test
  void replayedRequestIdPostsNothing() {
    UUID requestId = UUID.randomUUID();
    when(repo.userExists(USER)).thenReturn(true);
    when(repo.insertAction(eq(requestId), anyLong(), any(), anyLong(), any(), anyLong()))
        .thenReturn(false);
    when(repo.account(USER)).thenReturn(new Account(0L, 0L));

    service().reclaim(ADMIN, USER, request(requestId, 500L, "Duplicate click"));

    verify(ledger, never()).reverseEarned(anyLong(), any(), anyLong());
    verify(ledger, never()).earn(anyLong(), any(), any(), anyLong());
  }

  @Test
  void reclaimReversesEarnedKeyedByRequestId() {
    UUID requestId = UUID.randomUUID();
    when(repo.userExists(USER)).thenReturn(true);
    when(repo.insertAction(requestId, USER, "RECLAIM", 500L, "Improper earning", ADMIN))
        .thenReturn(true);
    when(repo.account(USER)).thenReturn(new Account(0L, 500L));

    service().reclaim(ADMIN, USER, request(requestId, 500L, "Improper earning"));

    verify(ledger).reverseEarned(USER, "admin:" + requestId, 500L);
  }

  @Test
  void unknownMemberIsNotFoundAndPostsNothing() {
    when(repo.userExists(USER)).thenReturn(false);

    assertThatThrownBy(() -> service().grant(ADMIN, USER, request(UUID.randomUUID(), 10L, "x")))
        .isInstanceOf(ApiException.class);
    verify(ledger, never()).earn(anyLong(), any(), any(), anyLong());
  }
}
