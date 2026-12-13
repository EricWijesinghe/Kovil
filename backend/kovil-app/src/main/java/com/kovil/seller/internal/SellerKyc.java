package com.kovil.seller.internal;

import com.kovil.seller.api.SellerDtos.KycDocument;
import com.kovil.seller.api.SellerDtos.KycSummary;
import java.util.List;

/** Derives the admin KYC view from seller state. No separate KYC document table exists yet. */
final class SellerKyc {

  static final String APPLICANT_LEVEL = "L0";
  private static final int VISIBLE_TAIL = 3;
  private static final int BIZ_REG_DIGITS = 10;
  private static final String MASKED_SERIAL = "•••••";

  private SellerKyc() {}

  static KycSummary summary(
      String level, String kycStatus, String bizDocStatus, String regNo, String salesRegNo) {
    return new KycSummary(
        level,
        maskBizRegNo(regNo),
        maskTail(salesRegNo),
        List.of(
            new KycDocument("BUSINESS_REG", bizDocStatus),
            new KycDocument("SALES_REG", salesRegNo == null ? "NOT_PROVIDED" : "SUBMITTED"),
            new KycDocument("EKYC_L2", ekycStatus(kycStatus))));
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

  /**
   * Business registration number as the prototype shows it (214-86-•••••): the office and type
   * codes stay, the serial and check digits are hidden. Values that are not ten digits fall back to
   * {@link #maskTail}.
   */
  static String maskBizRegNo(String value) {
    if (value == null) {
      return null;
    }
    String digits = value.replace("-", "");
    if (digits.length() != BIZ_REG_DIGITS || !digits.chars().allMatch(Character::isDigit)) {
      return maskTail(value);
    }
    return digits.substring(0, 3) + "-" + digits.substring(3, 5) + "-" + MASKED_SERIAL;
  }

  /** Hides all but the last three characters of a registration number. */
  static String maskTail(String value) {
    if (value == null) {
      return null;
    }
    int hidden = Math.max(0, value.length() - VISIBLE_TAIL);
    return "*".repeat(hidden) + value.substring(hidden);
  }
}
