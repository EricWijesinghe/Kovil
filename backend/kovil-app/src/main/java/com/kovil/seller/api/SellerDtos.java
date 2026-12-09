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

  /**
   * Application status for the applicant. draft is set only for REJECTED applications, so the
   * applicant can correct and resubmit the same details (owner-only; identity fields decrypted).
   */
  public record ApplicationView(
      UUID id,
      String status,
      String reviewNote,
      Instant submittedAt,
      Instant updatedAt,
      ApplicationDraft draft) {}

  /** Required clauses (terms, fee notice, personal-data entrustment) must all be true. */
  public record TermsAgreement(
      String termsVersion,
      String feeNoticeVersion,
      boolean termsAccepted,
      boolean feeNoticeAccepted,
      boolean privacyEntrustmentAccepted,
      boolean marketingOptIn) {}

  /**
   * Current terms versions; agreedAt is null until the approved seller agreed to these versions.
   */
  public record TermsStatus(
      String termsVersion, String feeNoticeVersion, boolean agreed, Instant agreedAt) {}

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

  public record AdminSellerKyc(
      UUID id, String shopName, KycSummary kyc, List<KycHistoryEntry> history, UUID userPublicId) {}

  public record AdminApplicationView(
      UUID id,
      String status,
      String reviewNote,
      Instant submittedAt,
      Instant updatedAt,
      KycSummary kyc) {}

  public record RejectRequest(String reason) {}
}
