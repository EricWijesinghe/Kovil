package com.kovil.returns.internal;

import com.kovil.returns.api.ReturnReason;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** 청약철회 window and evidence limits. Window is counted from receipt (delivered_at). */
final class ReturnPolicy {

  /** shortcut: fixed 7-day window for all lines, upgrade to per-policy-version rows for F07. */
  static final int WINDOW_DAYS = 7;

  static final int MAX_PHOTOS = 5;
  static final Pattern PHOTO_KEY = Pattern.compile("^returns/[A-Za-z0-9._/-]{1,300}$");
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
  static void requirePhotosFor(ReturnReason reason, List<String> photos) {
    boolean sellerFault = reason == ReturnReason.DEFECTIVE || reason == ReturnReason.WRONG_ITEM;
    if (sellerFault && (photos == null || photos.isEmpty())) {
      throw ReturnErrors.invalid("photo required for defective or wrong item");
    }
  }

  static List<String> validPhotos(List<String> keys) {
    if (keys == null) {
      return List.of();
    }
    if (keys.size() > MAX_PHOTOS) {
      throw ReturnErrors.invalid("too many photos");
    }
    for (String key : keys) {
      if (!PHOTO_KEY.matcher(key).matches()) {
        throw ReturnErrors.invalid("photo key invalid");
      }
    }
    return keys;
  }
}
