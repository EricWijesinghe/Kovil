package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.PAYOUT_ACCOUNT_MANAGE;
import static com.kovil.shared.security.Permissions.SELLER_SETTLEMENT_READ;

import com.kovil.rbac.api.SellerAccessGuard;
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
 * Seller's own money. No id arrives in the path. Balance and payout history resolve the seller the
 * caller acts for, so a representative staff member reads the same settlement as the owner.
 */
@RestController
@RequestMapping("/v1/seller")
public class SellerPayoutController {

  private final SellerBalanceService balances;
  private final PayoutAccountService accounts;
  private final PayoutService payouts;
  private final SellerAccessGuard access;

  SellerPayoutController(
      SellerBalanceService balances,
      PayoutAccountService accounts,
      PayoutService payouts,
      SellerAccessGuard access) {
    this.balances = balances;
    this.accounts = accounts;
    this.payouts = payouts;
    this.access = access;
  }

  @GetMapping("/balance")
  @PreAuthorize("isAuthenticated()")
  public BalanceView balance(Authentication authentication) {
    long sellerId = settlementSeller(authentication);
    return balances.balance(sellerId);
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
  @PreAuthorize("isAuthenticated()")
  public List<PayoutView> payouts(Authentication authentication) {
    long sellerId = settlementSeller(authentication);
    return payouts.listForSeller(sellerId);
  }

  /** Seller id whose settlement the caller may read (seller:settlement:read); otherwise 403. */
  private long settlementSeller(Authentication authentication) {
    return access.requireSeller(Actor.from(authentication).userId(), SELLER_SETTLEMENT_READ);
  }
}
