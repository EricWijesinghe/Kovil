package com.kovil.trust.api;

/** SQL predicate that hides a seller's products while an EXPOSURE_BLOCK sanction is in force. */
public final class ExposureBlock {

  private ExposureBlock() {}

  /**
   * Predicate for a products alias. Read-only subquery on trust_sanction; the kind CHECK guarantees
   * expires_at is set, so the comparison to now() is enough.
   */
  public static String sellerNotBlocked(String productAlias) {
    return "NOT EXISTS (SELECT 1 FROM trust_sanction ts"
        + " WHERE ts.subject_type = 'USER' AND ts.subject_user_id = "
        + productAlias
        + ".seller_id AND ts.kind = 'EXPOSURE_BLOCK' AND ts.status = 'ACTIVE'"
        + " AND ts.expires_at > now())";
  }
}
