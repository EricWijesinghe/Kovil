package com.kovil.order.internal;

import com.kovil.order.api.TrackingAnomalyType;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/** Pure invoice-monitor rules (spec 2.13 / A-14). Each rule is a separate predicate. */
final class TrackingAnomaly {

  /**
   * Dispatch deadline after payment. shortcut: calendar days, not the 2 business days of S-05;
   * upgrade with a KR holiday calendar.
   */
  static final Duration DISPATCH_DEADLINE = Duration.ofDays(2);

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

  /** Matched rows per category at {@code now}; every category is present, zero when clean. */
  static Map<TrackingAnomalyType, Long> countByType(List<TrackingFacts> facts, Instant now) {
    Map<TrackingAnomalyType, Long> counts = new EnumMap<>(TrackingAnomalyType.class);
    for (TrackingAnomalyType type : TrackingAnomalyType.values()) {
      counts.put(type, 0L);
    }
    for (TrackingFacts f : facts) {
      for (TrackingAnomalyType type : classify(f, now)) {
        counts.merge(type, 1L, Long::sum);
      }
    }
    return counts;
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
    return unpaidEntry && f.paidAt() != null && !now.isBefore(f.paidAt().plus(DISPATCH_DEADLINE));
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
