package com.kovil.seller.internal;

import com.kovil.seller.api.SellerDtos.KycDocument;
import com.kovil.seller.api.SellerDtos.KycSummary;
import java.util.List;
import java.util.Map;

/** Derives the admin KYC view from seller state. No separate KYC document table exists yet. */
final class SellerKyc {

  static final String APPLICANT_LEVEL = "L0";
  private static final int VISIBLE_TAIL = 3;

  private SellerKyc() {}

  static KycSummary summary(
      String level, String kycStatus, String bizDocStatus, String regNo, String salesRegNo) {
    return summary(level, kycStatus, bizDocStatus, regNo, salesRegNo, Map.of());
  }

  /** previewUrls is keyed by document type; a missing key means no uploaded file to preview. */
  static KycSummary summary(
      String level,
      String kycStatus,
      String bizDocStatus,
      String regNo,
      String salesRegNo,
      Map<String, String> previewUrls) {
    return new KycSummary(
        level,
        maskTail(regNo),
        maskTail(salesRegNo),
        List.of(
            new KycDocument("BUSINESS_REG", bizDocStatus, previewUrls.get("BUSINESS_REG")),
            new KycDocument(
                "SALES_REG",
                salesRegNo == null ? "NOT_PROVIDED" : "SUBMITTED",
                previewUrls.get("SALES_REG")),
            new KycDocument("EKYC_L2", ekycStatus(kycStatus), null)));
  }

  /** Business registration document status while an application is still open or decided. */
  static String bizDocStatus(SellerApplicationStatus status) {
    return switch (status) {
      case REQUESTED, VERIFYING -> "PENDING_REVIEW";
      case APPROVED -> "VERIFIED";
      case REJECTED -> "REJECTED";
    };
  }

  static String ekycStatus(String kycStatus) {
    return switch (kycStatus) {
      case "L2_APPROVED" -> "APPROVED";
      case "PENDING_L2" -> "PENDING";
      case "L2_REJECTED" -> "REJECTED";
      default -> "NOT_STARTED";
    };
  }

  /** Hides all but the last three characters of a business registration number. */
  static String maskTail(String value) {
    if (value == null) {
      return null;
    }
    int hidden = Math.max(0, value.length() - VISIBLE_TAIL);
    return "*".repeat(hidden) + value.substring(hidden);
  }
}
