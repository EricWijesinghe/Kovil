package com.kovil.seller.api;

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

  /**
   * One onboarding document as the applicant sees it; rejectReason is set when reviewers refused
   * it.
   */
  public record DocumentView(String docType, UUID mediaId, String rejectReason) {}

  /** Admin refusal of one document; reason is shown to the applicant verbatim. */
  public record DocumentRejectRequest(String reason) {}

  /** Seller terms and fee notice agreement state for the caller. */
  public record TermsStatus(String termsVersion, String feeNoticeVersion, boolean agreed) {}

  /** Agreement to the exact versions the client rendered. Stale versions are refused. */
  public record TermsAgreement(String termsVersion, String feeNoticeVersion) {}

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

  public record AdminSellerItem(UUID id, String shopName, String kyc, Instant createdAt) {}

  /**
   * One KYC document: type BUSINESS_REG | SALES_REG | EKYC_L2, status derived from seller state.
   */
  public record KycDocument(String type, String status) {}

  /** level = tier (L0 applicant, L1, L2); bizRegNoMasked shows only the last three characters. */
  public record KycSummary(
      String level, String bizRegNoMasked, String salesRegNo, List<KycDocument> documents) {}

  public record KycHistoryEntry(
      String status, String reviewNote, Instant submittedAt, Instant updatedAt) {}

  /** contact is the seller's contact person phone or email, as entered at application. */
  public record AdminSellerKyc(
      UUID id,
      String shopName,
      KycSummary kyc,
      List<KycHistoryEntry> history,
      UUID userPublicId,
      String contact) {}

  /** One seller penalty-ledger entry; kind is SOLD_OUT_WARNING or EXPOSURE_BLOCK. */
  public record WarningEntry(String kind, Instant createdAt) {}

  /**
   * Last-30-day quality metrics. Percent fields are rounded to one decimal. warningCount is
   * cumulative; exposureBlockedUntil is null when no exposure block is active.
   */
  public record SellerQualityMetrics(
      double soldOutRatePercent,
      double soldOutLimitPercent,
      long soldOutCancels,
      long orders,
      double claimRatePercent,
      long claims,
      int warningCount,
      int warningLimit,
      Instant exposureBlockedUntil,
      List<WarningEntry> warnings) {}

  public record AdminApplicationView(
      UUID id,
      String status,
      String reviewNote,
      Instant submittedAt,
      Instant updatedAt,
      KycSummary kyc) {}

  public record RejectRequest(String reason) {}

  /** Seller warning history (S-31). Cumulative count drives the 3-warning exposure block. */
  public record WarningView(
      int count,
      int threshold,
      int blockDays,
      Instant exposureBlockedUntil,
      List<WarningEntry> history) {}
}
