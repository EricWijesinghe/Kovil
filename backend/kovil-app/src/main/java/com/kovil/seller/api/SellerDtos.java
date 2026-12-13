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
   * Seller list row. solutionName is the connected ERP (null: none); sellerStatus is the derived
   * state.
   */
  public record AdminSellerItem(
      UUID id,
      String shopName,
      String kyc,
      Instant createdAt,
      String solutionName,
      SellerStatus sellerStatus) {}

  /**
   * ACTIVE sells normally; RESTRICTED has an unexpired exposure block; SUSPENDED has an active
   * suspension.
   */
  public enum SellerStatus {
    ACTIVE,
    RESTRICTED,
    SUSPENDED
  }

  /** Tab counts for the seller screen: applications still open, and sellers by derived status. */
  public record SellerCounts(long applications, long active, long restricted, long suspended) {}

  /**
   * One KYC document: type BUSINESS_REG | SALES_REG | EKYC_L2, status derived from seller state.
   */
  public record KycDocument(String type, String status) {}

  /**
   * level = tier (L0 applicant, L1, L2); bizRegNoMasked keeps only the office and type codes
   * (214-86-•••••).
   */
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
   * cumulative; exposureBlockedUntil is null when no exposure block is active. avgResponseHours is
   * null when the seller sent no reply in the window. openOrders counts unfinished seller orders
   * (paid, preparing, shipped), not window-bound. lateDispatches counts window orders that missed
   * their ship-by deadline, shipped or not.
   */
  public record SellerQualityMetrics(
      double soldOutRatePercent,
      double soldOutLimitPercent,
      long soldOutCancels,
      long orders,
      double claimRatePercent,
      long claims,
      Double avgResponseHours,
      long openOrders,
      long lateDispatches,
      int warningCount,
      int warningLimit,
      Instant exposureBlockedUntil,
      List<WarningEntry> warnings) {}

  /** shopName is the applicant's display name (the shop name on the application). */
  public record AdminApplicationView(
      UUID id,
      String shopName,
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
