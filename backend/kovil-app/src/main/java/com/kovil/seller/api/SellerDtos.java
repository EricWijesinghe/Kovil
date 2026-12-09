package com.kovil.seller.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Request and response shapes for the seller module (openapi.yaml schemas). */
public final class SellerDtos {

  private SellerDtos() {}

  public record Address(String road, String detail, String postalCode) {}

  /**
   * docType is BUSINESS_REG or SALES_REG. mediaId is a READY SELLER_DOC upload owned by the caller.
   */
  public record DocumentRequest(String docType, UUID mediaId) {}

  public record ApplicationDraft(
      String businessType,
      String displayName,
      String regNo,
      String salesRegNo,
      String representative,
      String contact,
      Address address) {}

  public record ApplicationView(
      UUID id, String status, String reviewNote, Instant submittedAt, Instant updatedAt) {}

  public record ProfileView(
      String displayName,
      String businessType,
      String businessNoMasked,
      String salesRegNoMasked,
      String kycStatus,
      String tier,
      String payoutStatus) {}

  /**
   * Sold-out quality over the last 30 days; rate is cancels / orders in percent, 0 when no orders.
   */
  public record SellerQuality(long orders, long soldOutCancels, double soldOutRatePercent) {}

  /** Penalty ledger row: SOLD_OUT_WARNING or EXPOSURE_BLOCK, reason null for automatic warnings. */
  public record PenaltyEntry(String kind, String reason, Instant createdAt, Instant expiresAt) {}

  public record ExposureBlockRequest(@NotBlank @Size(max = 500) String reason) {}

  public record AdminSellerItem(
      UUID id, String shopName, String kyc, Instant createdAt, double soldOutRatePercent) {}

  /**
   * One KYC document: type BUSINESS_REG | SALES_REG | EKYC_L2, status derived from seller state.
   */
  public record KycDocument(String type, String status) {}

  /** level = tier (L0 applicant, L1, L2); bizRegNoMasked shows only the last three characters. */
  public record KycSummary(
      String level, String bizRegNoMasked, String salesRegNo, List<KycDocument> documents) {}

  public record KycHistoryEntry(
      String status, String reviewNote, Instant submittedAt, Instant updatedAt) {}

  public record AdminSellerKyc(
      UUID id,
      String shopName,
      KycSummary kyc,
      List<KycHistoryEntry> history,
      UUID userPublicId,
      SellerQuality quality,
      List<PenaltyEntry> penalties) {}

  public record AdminApplicationView(
      UUID id,
      String status,
      String reviewNote,
      Instant submittedAt,
      Instant updatedAt,
      KycSummary kyc) {}

  public record RejectRequest(String reason) {}
}
