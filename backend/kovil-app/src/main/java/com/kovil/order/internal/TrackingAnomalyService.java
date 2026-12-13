package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.TrackingAnomalyItem;
import com.kovil.order.api.TrackingAnomalyType;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff invoice monitor: classifies every seller order and flattens one row per matched category.
 */
@Service
public class TrackingAnomalyService {

  private final TrackingAnomalyRepository repo;
  private final Clock clock;

  TrackingAnomalyService(TrackingAnomalyRepository repo, Clock clock) {
    this.repo = repo;
    this.clock = clock;
  }

  /** All anomalies, or only {@code filter} when given. */
  @Transactional(readOnly = true)
  public List<TrackingAnomalyItem> list(TrackingAnomalyType filter) {
    Instant now = clock.instant();
    return repo.facts().stream()
        .flatMap(
            f ->
                TrackingAnomaly.classify(f, now).stream()
                    .filter(t -> filter == null || t == filter)
                    .map(t -> item(f, t)))
        .toList();
  }

  /** Count per category for the dashboard widget and the tab badges. Every category is present. */
  @Transactional(readOnly = true)
  public Map<TrackingAnomalyType, Long> counts() {
    Instant now = clock.instant();
    Map<TrackingAnomalyType, Long> counts = new EnumMap<>(TrackingAnomalyType.class);
    for (TrackingAnomalyType type : TrackingAnomalyType.values()) {
      counts.put(type, 0L);
    }
    repo.facts()
        .forEach(
            f -> TrackingAnomaly.classify(f, now).forEach(t -> counts.merge(t, 1L, Long::sum)));
    return counts;
  }

  private static TrackingAnomalyItem item(TrackingFacts f, TrackingAnomalyType type) {
    return new TrackingAnomalyItem(
        f.sellerOrderId(),
        f.orderNo(),
        f.sellerId(),
        f.sellerPublicId(),
        f.status().name(),
        f.trackingNo(),
        type,
        TrackingAnomaly.referenceAt(type, f),
        f.shopName(),
        f.carrierCode());
  }
}
