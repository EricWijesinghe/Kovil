package com.kovil.catalog.internal;

import com.kovil.shared.scheduling.HeartbeatJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Refreshes product_facet_counts every 60 s without blocking readers. Off unless the flag is on.
 */
@Component
@ConditionalOnProperty(name = "kovil.scale.facet-mv.enabled", havingValue = "true")
class FacetViewRefresh {

  private static final Logger LOG = LoggerFactory.getLogger(FacetViewRefresh.class);

  private final JdbcClient jdbc;

  FacetViewRefresh(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @HeartbeatJob(value = "facet-view-refresh", maxLagMinutes = 5)
  @Scheduled(fixedDelayString = "${kovil.catalog.facet-refresh-ms:60000}")
  void run() {
    jdbc.sql("REFRESH MATERIALIZED VIEW CONCURRENTLY product_facet_counts").update();
    LOG.debug("product facet counts refreshed");
  }
}
