package com.kovil.order.internal;

import com.kovil.order.api.TrackingAnomalyType;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;

/** Pure invoice-monitor rules (spec 2.13 / A-14). Each rule is a separate predicate. */
final class TrackingAnomaly {

  /** Spec S-05: invoice entry is due 2 business days after payment (KST, weekends skipped). */
  static final int DISPATCH_BUSINESS_DAYS = 2;

  /**
   * shortcut: weekends only, no KR public-holiday calendar; upgrade by skipping listed holidays.
   */
  private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Seoul");

  static final Duration COLLECTION_DEADLINE = Duration.ofHours(48);

  private static final String DELIVERED = "DELIVERED";

  private TrackingAnomaly() {}

  /** Every category the facts match at {@code now}, in enum order. */
  static List<TrackingAnomalyType> classify(TrackingFacts f, Instant now) {
    EnumSet<TrackingAnomalyType> found = EnumSet.noneOf(TrackingAnomalyType.class);
    if (missingEntry(f, now)) {
      found.add(TrackingAnomalyType.MISSING_ENTRY);
    }
    if (notCollected(f, now)) {
      found.add(TrackingAnomalyType.NOT_COLLECTED_48H);
    }
    if (deliveredWithoutCollection(f)) {
      found.add(TrackingAnomalyType.DELIVERED_NO_COLLECTION);
    }
    if (duplicateTracking(f)) {
      found.add(TrackingAnomalyType.DUPLICATE_TRACKING);
    }
    return List.copyOf(found);
  }

  /** Reference instant a rule measures from, for display. */
  static Instant referenceAt(TrackingAnomalyType type, TrackingFacts f) {
    return switch (type) {
      case MISSING_ENTRY -> f.paidAt();
      case NOT_COLLECTED_48H, DELIVERED_NO_COLLECTION, DUPLICATE_TRACKING -> f.shippedAt();
    };
  }

  static boolean missingEntry(TrackingFacts f, Instant now) {
    boolean unpaidEntry =
        f.trackingNo() == null
            && (f.status() == OrderState.PAID || f.status() == OrderState.PREPARING);
    return unpaidEntry && f.paidAt() != null && !now.isBefore(dispatchDeadline(f.paidAt()));
  }

  /**
   * The instant the invoice is due: the same KST time of day, {@link #DISPATCH_BUSINESS_DAYS}
   * weekdays later.
   */
  static Instant dispatchDeadline(Instant paidAt) {
    return dispatchDeadline(paidAt, DISPATCH_BUSINESS_DAYS);
  }

  /** Same rule with the seller's own 발송 기한 (store setting, 1-7 business days). */
  static Instant dispatchDeadline(Instant paidAt, int businessDays) {
    var paid = paidAt.atZone(BUSINESS_ZONE);
    LocalDate day = paid.toLocalDate();
    for (int added = 0; added < businessDays; ) {
      day = day.plusDays(1);
      if (!isWeekend(day)) {
        added++;
      }
    }
    return day.atTime(paid.toLocalTime()).atZone(BUSINESS_ZONE).toInstant();
  }

  private static boolean isWeekend(LocalDate day) {
    return day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY;
  }

  static boolean notCollected(TrackingFacts f, Instant now) {
    boolean entered = f.trackingNo() != null && f.shippedAt() != null;
    return entered
        && !f.collected()
        && !DELIVERED.equals(f.shipmentStatus())
        && !now.isBefore(f.shippedAt().plus(COLLECTION_DEADLINE));
  }

  static boolean deliveredWithoutCollection(TrackingFacts f) {
    return DELIVERED.equals(f.shipmentStatus()) && !f.collected();
  }

  static boolean duplicateTracking(TrackingFacts f) {
    return f.trackingNo() != null && f.trackingUses() > 1;
  }
}
