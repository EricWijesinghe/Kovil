package com.kovil.trust.internal;

import com.kovil.trust.api.SanctionKind;
import com.kovil.trust.api.TrustDtos.SubjectType;
import com.kovil.trust.api.TrustDtos.TakedownStatus;
import com.kovil.trust.api.TrustReason;
import java.time.Duration;
import java.time.Instant;

/** Pure rules for trust and safety. No I/O, so every branch is unit-tested. */
final class TrustPolicy {

  /**
   * Counter-notice window before a removed listing may be restored (shortcut: flat 14 days, not
   * business days).
   */
  static final Duration COUNTER_RESTORE_WINDOW = Duration.ofDays(14);

  private TrustPolicy() {}

  /** Fixed length of a manual or automatic new-product exposure block. */
  static final Duration EXPOSURE_BLOCK_WINDOW = Duration.ofDays(14);

  static void requireKindFits(SubjectType subject, SanctionKind kind) {
    boolean productKind = kind == SanctionKind.WARN || kind == SanctionKind.LISTING_REMOVAL;
    boolean userKind = kind != SanctionKind.LISTING_REMOVAL;
    boolean fits = subject == SubjectType.PRODUCT ? productKind : userKind;
    if (!fits) {
      throw TrustErrors.invalid(kind + " does not apply to " + subject);
    }
  }

  static void requireFutureExpiry(Instant expiresAt, Instant now) {
    if (expiresAt != null && !expiresAt.isAfter(now)) {
      throw TrustErrors.invalid("expiresAt must be in the future");
    }
  }

  static void requireDetailForOther(TrustReason reason, String detail) {
    if (reason == TrustReason.OTHER && (detail == null || detail.isBlank())) {
      throw TrustErrors.invalid("detail is required when reason is OTHER");
    }
  }

  static void requireGoodFaith(boolean attested) {
    if (!attested) {
      throw TrustErrors.invalid("good-faith attestation is required");
    }
  }

  static void requireConsent(boolean consent) {
    if (!consent) {
      throw TrustErrors.invalid("consent to jurisdiction is required");
    }
  }

  static boolean restoreAllowed(TakedownStatus status, Instant restoreAfter, Instant now) {
    if (status == TakedownStatus.REMOVED) {
      return true;
    }
    return status == TakedownStatus.COUNTER_NOTICED
        && restoreAfter != null
        && !restoreAfter.isAfter(now);
  }

  static Instant restoreAfter(Instant now) {
    return now.plus(COUNTER_RESTORE_WINDOW);
  }

  /** Expiry for a sanction kind whose length is fixed by policy; null when the caller sets it. */
  static Instant fixedExpiry(SanctionKind kind, Instant now) {
    return kind == SanctionKind.EXPOSURE_BLOCK ? now.plus(EXPOSURE_BLOCK_WINDOW) : null;
  }

  static boolean stillInForce(Instant expiresAt, Instant now) {
    return expiresAt == null || expiresAt.isAfter(now);
  }
}
