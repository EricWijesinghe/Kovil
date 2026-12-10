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

  /**
   * One seller order line. Fee amounts are the split at order time; rates are the snapshot stored
   * with it. refundedPayableKrw is the seller share already clawed back.
   */
  public record SettlementLineView(
      UUID sellerOrderId,
      UUID orderId,
      Instant createdAt,
      String status,
      long grossKrw,
      long commissionKrw,
      long pgFeeKrw,
      long payableKrw,
      long refundedPayableKrw,
      int commissionRateBp,
      int pgFeeRateBp,
      long sellerCouponDiscountKrw,
      Instant releaseAt,
      Instant releasedAt,
      String paymentMethod) {}

  /**
   * One published rate change (version above the opening rate). Rates are basis points. Sales fee
   * changes carry categoryId and categoryName (English, slug fallback); payment fee changes carry
   * method (OVERSEAS_CARD, DOMESTIC_CARD, BANK_TRANSFER). previousRateBp is null when the category
   * or method has no earlier version.
   */
  public record FeeNoticeView(
      String kind,
      Long categoryId,
      String categoryName,
      String method,
      Integer previousRateBp,
      int rateBp,
      Instant effectiveFrom,
      Instant publishedAt) {}

  /**
   * expectedKrw: remaining payable of non-reversed lines (purchase-confirmed, not yet released plus
   * released). completedKrw: remaining payable of released lines. Totals cover the whole period;
   * lines may be capped.
   */
  public record SettlementStatementView(
      LocalDate from,
      LocalDate to,
      long expectedKrw,
      long completedKrw,
      long grossKrw,
      long commissionKrw,
      long pgFeeKrw,
      List<SettlementLineView> lines) {}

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
  /**
   * Weekly statement. commissionKrw is the total platform fee (sales plus payment commission).
   * statementKrw = paymentKrw - salesCommissionKrw - paymentCommissionKrw + couponPointKrw.
   * persisted is false for a live figure not yet saved; payoutBatchId is set once a payout is
   * proposed.
   */
  public record WeeklyStatement(
      LocalDate weekStart,
      LocalDate weekEnd,
      long paymentKrw,
      long refundKrw,
      long commissionKrw,
      long salesCommissionKrw,
      long paymentCommissionKrw,
      long couponPointKrw,
      long statementKrw,
      long sellerPayableKrw,
      long payoutKrw,
      long netPayableKrw,
      UUID payoutBatchId,
      boolean persisted) {}

  /**
   * One seller's week (read-only, live from the ledger and released seller lines). payableKrw is
   * the seller payable released in the week; it sums to the statement's sellerPayableKrw across
   * sellers.
   */
  public record WeeklySellerRow(
      long sellerId,
      long lineCount,
      long grossKrw,
      long commissionKrw,
      long pgFeeKrw,
      long payableKrw) {}

  /** Per-seller rows for a week. sellerCount counts rows with a payable above zero. */
  public record WeeklySellers(
      LocalDate weekStart, int sellerCount, List<WeeklySellerRow> sellers) {}
}
