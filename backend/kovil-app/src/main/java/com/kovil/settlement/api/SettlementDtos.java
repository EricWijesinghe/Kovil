package com.kovil.settlement.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Request and response bodies for settlement endpoints. Money is KRW as signed long. */
public final class SettlementDtos {

  private SettlementDtos() {}

  public record AccountRequest(
      @NotBlank @Pattern(regexp = "[0-9]{3}") String bankCode,
      @NotBlank @Pattern(regexp = "[0-9]{6,20}") String accountNo) {}

  public record AccountView(
      String bankCode, String maskedAccount, Instant setAt, Instant holdEndsAt) {}

  /** availableKrw: payable not yet reserved. pendingKrw: sold, awaiting 구매확정 or D+N. */
  public record BalanceView(
      long availableKrw, long reservedKrw, long pendingKrw, long paidOutKrw) {}

  public record ProposeRequest(@NotNull UUID sellerId, @Positive long amountKrw) {}

  public record PayoutView(
      UUID id,
      UUID sellerId,
      long amountKrw,
      String status,
      long proposedBy,
      Long approvedBy,
      Instant proposedAt,
      Instant decidedAt) {}

  public record BatchView(UUID batchId, int proposed) {}

  public record JournalSummary(String eventType, long journals, long pgClearingKrw) {}

  public record ReconciliationReport(
      LocalDate date,
      List<JournalSummary> journals,
      long unbalancedJournals,
      long paymentsKrw,
      long pgClearingPostedKrw,
      long differenceKrw) {}

  /**
   * Weekly statement, Monday to Monday (Asia/Seoul), summed from the ledger. netPayableKrw is the
   * seller payable still owed after proposed payouts.
   */
  public record WeeklyStatement(
      LocalDate weekStart,
      LocalDate weekEnd,
      long paymentKrw,
      long refundKrw,
      long commissionKrw,
      long sellerPayableKrw,
      long payoutKrw,
      long netPayableKrw) {}
}
