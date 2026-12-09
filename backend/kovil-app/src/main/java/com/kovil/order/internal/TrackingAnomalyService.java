package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.TrackingAnomalyItem;
import com.kovil.order.api.OrderDtos.TrackingAnomalySummary;
import com.kovil.order.api.TrackingAnomalyType;
import java.time.Clock;
import java.time.Instant;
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

  @Transactional(readOnly = true)
  public TrackingAnomalySummary summary() {
    Map<TrackingAnomalyType, Long> counts =
        TrackingAnomaly.countByType(repo.facts(), clock.instant());
    return new TrackingAnomalySummary(
        counts, counts.values().stream().mapToLong(Long::longValue).sum());
  }

  private static TrackingAnomalyItem item(TrackingFacts f, TrackingAnomalyType type) {
    return new TrackingAnomalyItem(
        f.sellerOrderId(),
        f.orderNo(),
        f.sellerId(),
        f.status().name(),
        f.trackingNo(),
        type,
        TrackingAnomaly.referenceAt(type, f));
  }
}
