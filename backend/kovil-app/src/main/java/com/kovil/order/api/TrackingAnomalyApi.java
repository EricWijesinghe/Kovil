package com.kovil.order.api;

import com.kovil.order.internal.TrackingAnomalyService;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Cross-module read of the invoice anomaly monitor, for the console dashboard. */
@Service
public class TrackingAnomalyApi {

  private final TrackingAnomalyService anomalies;

  public TrackingAnomalyApi(TrackingAnomalyService anomalies) {
    this.anomalies = anomalies;
  }

  /** Seller orders that match at least one anomaly category. */
  public long flaggedOrderCount() {
    return anomalies.list(null).stream()
        .map(OrderDtos.TrackingAnomalyItem::sellerOrderId)
        .distinct()
        .count();
  }

  /** Anomaly items per category; every category is present, zero when clear. */
  public Map<TrackingAnomalyType, Long> itemCountsByType() {
    Map<TrackingAnomalyType, Long> counts = new EnumMap<>(TrackingAnomalyType.class);
    for (TrackingAnomalyType type : TrackingAnomalyType.values()) {
      counts.put(type, 0L);
    }
    anomalies.list(null).stream()
        .collect(Collectors.groupingBy(OrderDtos.TrackingAnomalyItem::type, Collectors.counting()))
        .forEach(counts::put);
    return counts;
  }
}
