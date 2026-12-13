package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.BALANCE_READ;
import static com.kovil.settlement.api.SettlementPermissions.PAYOUT_ACCOUNT_MANAGE;
import static com.kovil.shared.security.Permissions.SELLER_SETTLEMENT_READ;

import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.rbac.api.SellerStaffGuards;
import com.kovil.settlement.api.SettlementDtos.AccountRequest;
import com.kovil.settlement.api.SettlementDtos.AccountView;
import com.kovil.settlement.api.SettlementDtos.BalanceView;
import com.kovil.settlement.api.SettlementDtos.PayoutView;
import com.kovil.settlement.internal.PayoutAccountService;
import com.kovil.settlement.internal.PayoutService;
import com.kovil.settlement.internal.SellerBalanceService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Seller's own money; no seller id arrives in the path. Balance and payout history admit staff with
 * seller:settlement:read (acting for their store); the payout account stays owner-only (SELLER
 * role), so staff can never read or redirect where the money goes.
 */
@RestController
@RequestMapping("/v1/seller")
public class SellerPayoutController {

  private static final String READ =
      "hasAuthority('" + BALANCE_READ + "') or " + SellerStaffGuards.SETTLEMENT;

  private final SellerBalanceService balances;
  private final PayoutAccountService accounts;
  private final PayoutService payouts;
  private final SellerAccessGuard guard;

  SellerPayoutController(
      SellerBalanceService balances,
      PayoutAccountService accounts,
      PayoutService payouts,
      SellerAccessGuard guard) {
    this.balances = balances;
    this.accounts = accounts;
    this.payouts = payouts;
    this.guard = guard;
  }

  @GetMapping("/balance")
  @PreAuthorize(READ)
  public BalanceView balance(Authentication authentication) {
    return balances.balance(guard.actingSeller(authentication, SELLER_SETTLEMENT_READ));
  }

  @GetMapping("/payout-account")
  @PreAuthorize("hasAuthority('" + PAYOUT_ACCOUNT_MANAGE + "')")
  public Optional<AccountView> account(Authentication authentication) {
    return accounts.find(Actor.from(authentication).userId());
  }

  @PutMapping("/payout-account")
  @PreAuthorize("hasAuthority('" + PAYOUT_ACCOUNT_MANAGE + "')")
  public AccountView saveAccount(
      Authentication authentication, @Valid @RequestBody AccountRequest request) {
    return accounts.save(Actor.from(authentication).userId(), request);
  }

  @GetMapping("/payouts")
  @PreAuthorize(READ)
  public List<PayoutView> payouts(Authentication authentication) {
    return payouts.listForSeller(guard.actingSeller(authentication, SELLER_SETTLEMENT_READ));
  }
}
