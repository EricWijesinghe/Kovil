package com.kovil.payment.api;

/**
 * Refund account as sent by the buyer. Validated by {@link RefundAccount} in {@link #toAccount()},
 * so a malformed account is a 422 before any state changes.
 */
public record RefundAccountBody(String bankCode, String accountNumber, String holderName) {

  public RefundAccount toAccount() {
    return new RefundAccount(bankCode, accountNumber, holderName);
  }
}
