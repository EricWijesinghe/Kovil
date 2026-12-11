package com.kovil.settlement.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.settlement.internal.PayoutAccountService;
import com.kovil.settlement.internal.PayoutService;
import com.kovil.settlement.internal.SellerBalanceService;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Permissions;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class SellerPayoutControllerTest {

  private final SellerBalanceService balances = mock(SellerBalanceService.class);
  private final PayoutService payouts = mock(PayoutService.class);
  private final SellerAccessGuard access = mock(SellerAccessGuard.class);
  private final SellerPayoutController controller =
      new SellerPayoutController(balances, mock(PayoutAccountService.class), payouts, access);

  private static Authentication staffMember(long userId) {
    return new UsernamePasswordAuthenticationToken(
        String.valueOf(userId), null, List.of(new SimpleGrantedAuthority("ROLE_SELLER")));
  }

  @Test
  void representativeStaffReadsTheSellersBalanceThroughTheGrant() {
    when(access.requireSeller(42L, Permissions.SELLER_SETTLEMENT_READ)).thenReturn(7L);

    controller.balance(staffMember(42L));

    verify(balances).balance(7L);
  }

  @Test
  void payoutHistoryIsScopedToTheSellerNotTheStaffMember() {
    when(access.requireSeller(42L, Permissions.SELLER_SETTLEMENT_READ)).thenReturn(7L);

    controller.payouts(staffMember(42L));

    verify(payouts).listForSeller(eq(7L));
  }

  @Test
  void staffWithoutSettlementGrantIsRefused() {
    when(access.requireSeller(any(Long.class), eq(Permissions.SELLER_SETTLEMENT_READ)))
        .thenThrow(ProblemException.forbidden("seller permission required"));

    assertThatThrownBy(() -> controller.balance(staffMember(43L)))
        .isInstanceOf(ProblemException.class);
    assertThat(org.mockito.Mockito.mockingDetails(balances).getInvocations()).isEmpty();
  }
}
