package com.kovil.taxinvoice.api;

/** Port to the cash receipt provider (Toss cash-receipt API). Implementations are env-gated. */
public interface CashReceiptProvider {

  /** Issues one receipt. {@code orderId} is our row id, used as the idempotent key. */
  IssueResult issue(Command command);

  /** purpose is INCOME_DEDUCTION or EXPENSE_PROOF; identityNo is the raw phone or BRN. */
  record Command(
      String orderId, String orderName, long amountKrw, String purpose, String identityNo) {}

  record IssueResult(String receiptKey, String receiptUrl) {}
}
