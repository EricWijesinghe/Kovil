package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.settlement.api.SettlementDtos.PayoutView;
import com.kovil.settlement.api.SettlementDtos.SellerWeeklyStatement;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerStatementServiceTest {

  private static final LocalDate WED = LocalDate.of(2026, 12, 9);
  private static final LocalDate MON = LocalDate.of(2026, 12, 7);
  private static final Actor FINANCE = new Actor(9L, EnumSet.of(Role.ADMIN));
  private static final UUID STATEMENT = UUID.fromString("0190a000-0000-7000-8000-00000000000a");
  private static final UUID SELLER = UUID.fromString("0190a000-0000-7000-8000-00000000000b");

  private final SellerStatementRepository repository = mock(SellerStatementRepository.class);
  private final PayoutService payouts = mock(PayoutService.class);
  private final SellerStatementService service = new SellerStatementService(repository, payouts);

  private static SellerWeeklyStatement statement(long payable, UUID payoutId) {
    return new SellerWeeklyStatement(
        STATEMENT, SELLER, MON, MON.plusWeeks(1), 10_000, 1_000, 300, 500, payable, payoutId);
  }

  @Test
  void issueWritesTheMondayToMondayWeekOfAnyDay() {
    when(repository.statementsOfWeek(MON)).thenReturn(List.of(statement(9_200, null)));

    List<SellerWeeklyStatement> rows = service.issue(WED);

    assertThat(rows).hasSize(1);
    verify(repository)
        .insertWeek(
            MON,
            MON.plusWeeks(1),
            Instant.parse("2026-12-06T15:00:00Z"),
            Instant.parse("2026-12-13T15:00:00Z"));
  }

  @Test
  void requestPayoutProposesPayableOnceAndLinksIt() {
    UUID payoutId = UUID.randomUUID();
    when(repository.lock(STATEMENT)).thenReturn(Optional.of(statement(9_200, null)));
    when(payouts.propose(any(Actor.class), any(UUID.class), anyLong()))
        .thenReturn(
            new PayoutView(payoutId, SELLER, 9_200, "PROPOSED", 9L, null, Instant.EPOCH, null));

    SellerWeeklyStatement paid = service.requestPayout(FINANCE, STATEMENT);

    verify(payouts).propose(FINANCE, SELLER, 9_200);
    verify(repository).linkPayout(STATEMENT, payoutId);
    assertThat(paid.payoutId()).isEqualTo(payoutId);
  }

  @Test
  void secondPayoutRequestIsConflict() {
    when(repository.lock(STATEMENT)).thenReturn(Optional.of(statement(9_200, UUID.randomUUID())));

    assertThatThrownBy(() -> service.requestPayout(FINANCE, STATEMENT))
        .isInstanceOf(ProblemException.class);
    verify(payouts, never()).propose(any(), any(), anyLong());
  }

  @Test
  void emptyStatementIsNotPaid() {
    when(repository.lock(STATEMENT)).thenReturn(Optional.of(statement(0, null)));

    assertThatThrownBy(() -> service.requestPayout(FINANCE, STATEMENT))
        .isInstanceOf(ProblemException.class);
    verify(payouts, never()).propose(any(), any(), anyLong());
  }
}
