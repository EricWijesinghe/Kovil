package com.kovil.settlement.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.util.UUID;

/** Admin fee-policy payloads. Rates are basis points (100 bp = 1 %). */
public final class FeePolicyDtos {

  public static final int MAX_COMMISSION_BP = 3000;
  public static final int MAX_PAYMENT_BP = 1000;
  public static final String PAYMENT_METHODS = "OVERSEAS_CARD|DOMESTIC_CARD|BANK_TRANSFER";

  private FeePolicyDtos() {}

  /** One sales-commission version; categoryId is null for the default rate. */
  public record FeeVersionView(
      UUID id,
      Long categoryId,
      String categorySlug,
      int version,
      int rateBp,
      int pgPassThroughBp,
      Instant effectiveFrom,
      boolean pending,
      Long changedBy,
      Instant changedAt) {}

  public record CommissionChangeRequest(
      Long categoryId, @Min(0) @Max(MAX_COMMISSION_BP) int rateBp, Instant effectiveFrom) {}

  public record PaymentFeeView(
      UUID id,
      String method,
      int version,
      int rateBp,
      Instant effectiveFrom,
      boolean pending,
      Long changedBy,
      Instant changedAt) {}

  public record PaymentFeeChangeRequest(
      @NotBlank @Pattern(regexp = PAYMENT_METHODS) String method,
      @Min(0) @Max(MAX_PAYMENT_BP) int rateBp,
      Instant effectiveFrom) {}

  public record FeeChangeResult(UUID id, int version, Instant effectiveFrom) {}

  /** PG contract rate in basis points; null when not set (shown as "-"). */
  public record PgContractRateView(Integer rateBp) {}

  /** Null clears the rate back to not set. */
  public record PgContractRateChangeRequest(@Min(0) @Max(MAX_PAYMENT_BP) Integer rateBp) {}
}
