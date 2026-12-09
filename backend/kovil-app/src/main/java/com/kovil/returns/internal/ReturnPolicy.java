package com.kovil.returns.internal;

import com.kovil.returns.api.ReturnReason;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** 청약철회 window and evidence limits. Window is counted from receipt (delivered_at). */
final class ReturnPolicy {

  /** shortcut: fixed 7-day window for all lines, upgrade to per-policy-version rows for F07. */
  static final int WINDOW_DAYS = 7;

  static final int MAX_PHOTOS = 5;
  static final Set<String> RETURNABLE_SELLER_STATUS = Set.of("DELIVERED", "PURCHASE_CONFIRMED");

  private ReturnPolicy() {}

  static Instant windowEnd(Instant deliveredAt) {
    return deliveredAt.plus(Duration.ofDays(WINDOW_DAYS));
  }

  static void requireEligible(ReturnLine line, Instant now) {
    if (!RETURNABLE_SELLER_STATUS.contains(line.sellerStatus()) || line.deliveredAt() == null) {
      throw ReturnErrors.conflict(ReturnErrors.NOT_ELIGIBLE, "Order line is not delivered yet");
    }
    if (now.isAfter(windowEnd(line.deliveredAt()))) {
      throw ReturnErrors.conflict(ReturnErrors.WINDOW_CLOSED, "Return window has closed");
    }
  }

  /** Seller-fault claims (defect, wrong item) need at least one photo as evidence. */
  static void requirePhotosFor(ReturnReason reason, List<UUID> photos) {
    boolean sellerFault = reason == ReturnReason.DEFECTIVE || reason == ReturnReason.WRONG_ITEM;
    if (sellerFault && (photos == null || photos.isEmpty())) {
      throw ReturnErrors.invalid("photo required for defective or wrong item");
    }
  }

  /**
   * C-33 claim evidence: at most five distinct media ids (RETURN uploads, checked by the caller).
   */
  static List<UUID> validPhotos(List<UUID> mediaIds) {
    if (mediaIds == null) {
      return List.of();
    }
    if (mediaIds.size() > MAX_PHOTOS) {
      throw ReturnErrors.invalid("too many photos");
    }
    if (mediaIds.stream().anyMatch(Objects::isNull)
        || mediaIds.stream().distinct().count() != mediaIds.size()) {
      throw ReturnErrors.invalid("photo id invalid");
    }
    return mediaIds;
  }
}
