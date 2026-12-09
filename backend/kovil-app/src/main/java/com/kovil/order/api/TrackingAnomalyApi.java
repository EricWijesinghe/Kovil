package com.kovil.order.api;

import com.kovil.order.internal.TrackingAnomalyService;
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
}
