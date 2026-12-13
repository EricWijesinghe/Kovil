package com.kovil.payment.api;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * Bank account a virtual-account payment is refunded to. Toss requires refundReceiveAccount on a
 * VIRTUAL_ACCOUNT cancel. The bank code is Toss's code (2 or 3 digits), not the KFTC code.
 */
public record RefundAccount(String bankCode, String accountNumber, String holderName) {

  public RefundAccount {
    if (bankCode == null || !bankCode.matches("\\d{2,3}")) {
      throw invalid("refundAccount.bankCode must be 2-3 digits");
    }
    if (accountNumber == null || !accountNumber.matches("\\d{4,20}")) {
      throw invalid("refundAccount.accountNumber must be 4-20 digits");
    }
    if (holderName == null || !holderName.matches("[\\p{L} .'-]{1,20}")) {
      throw invalid("refundAccount.holderName must be 1-20 letters");
    }
  }

  /** Redacted: the account number and holder name must never reach logs. */
  @Override
  public String toString() {
    return "RefundAccount[bankCode=" + bankCode + ", accountNumber=***, holderName=***]";
  }

  private static ApiException invalid(String message) {
    return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, message);
  }
}
