package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.AccountRequest;
import com.kovil.settlement.api.SettlementDtos.AccountView;
import com.kovil.settlement.internal.PayoutAccountRepository.AccountRow;
import com.kovil.shared.crypto.FieldCipher;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Seller payout account. The account number is sealed on write and opened only at dispatch. */
@Service
public class PayoutAccountService {

  static final int MASK_VISIBLE = 4;

  private final PayoutAccountRepository repository;
  private final FieldCipher cipher;
  private final PayoutAccountHold accountHold;
  private final Clock clock;

  PayoutAccountService(
      PayoutAccountRepository repository,
      FieldCipher cipher,
      PayoutAccountHold accountHold,
      Clock clock) {
    this.repository = repository;
    this.cipher = cipher;
    this.accountHold = accountHold;
    this.clock = clock;
  }

  public AccountView save(long userId, AccountRequest request) {
    Instant now = clock.instant();
    String accountNo = request.accountNo();
    String last4 = accountNo.substring(accountNo.length() - MASK_VISIBLE);
    repository.upsert(userId, request.bankCode(), cipher.encrypt(accountNo), last4, now);
    return view(repository.find(userId).orElseThrow());
  }

  public Optional<AccountView> find(long userId) {
    return repository.find(userId).map(this::view);
  }

  Optional<AccountRow> row(long userId) {
    return repository.find(userId);
  }

  /** Decrypts only for the submit call; the plaintext is never logged or returned. */
  Target target(long userId) {
    return repository
        .find(userId)
        .map(r -> new Target(r.bankCode(), cipher.decrypt(r.accountEnc())))
        .orElseThrow(() -> new IllegalStateException("payout account missing for " + userId));
  }

  record Target(String bankCode, String accountNo) {}

  private AccountView view(AccountRow row) {
    return new AccountView(
        row.bankCode(), "****" + row.last4(), row.setAt(), accountHold.until(row.setAt()));
  }
}
