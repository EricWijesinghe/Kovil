package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.settlement.api.SettlementDtos.BalanceView;
import org.junit.jupiter.api.Test;

/** TG-F9: a payout the bank confirmed (COMPLETED) still counts as paid out. */
class SellerBalanceServiceTest {

  private static final long SELLER = 42L;

  private final LedgerRepository ledger = mock(LedgerRepository.class);
  private final PayoutRepository payouts = mock(PayoutRepository.class);
  private final SettlementRepository settlement = mock(SettlementRepository.class);
  private final SellerBalanceService service =
      new SellerBalanceService(ledger, payouts, settlement);

  @Test
  void paidOutCountsSentAndCompletedPayoutsAndReservedCountsProposedAndApproved() {
    // Arrange
    when(ledger.payableKrw(SELLER)).thenReturn(10_000L);
    when(payouts.sumByStatuses(SELLER, "PROPOSED", "APPROVED")).thenReturn(20_000L);
    when(settlement.pendingPayableKrw(SELLER)).thenReturn(30_000L);
    when(payouts.sumByStatuses(SELLER, "SENT", "COMPLETED")).thenReturn(57_828L);

    // Act
    BalanceView view = service.balance(SELLER);

    // Assert
    assertThat(view).isEqualTo(new BalanceView(10_000L, 20_000L, 30_000L, 57_828L));
  }
}
