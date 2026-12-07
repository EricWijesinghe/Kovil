package com.kovil.review.internal;

import com.kovil.shared.crypto.BodyMetricCipher;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Seals legacy plaintext review body metrics at boot (issue #172). Idempotent: only rows that still
 * hold plaintext are touched. The guard on the old values makes a concurrent user edit win.
 */
@Component
class ReviewMetricBackfill {

  private static final Logger LOG = LoggerFactory.getLogger(ReviewMetricBackfill.class);
  static final int BATCH = 200;

  private final JdbcClient jdbc;
  private final BodyMetricCipher metrics;

  ReviewMetricBackfill(JdbcClient jdbc, BodyMetricCipher metrics) {
    this.jdbc = jdbc;
    this.metrics = metrics;
  }

  @EventListener(ApplicationReadyEvent.class)
  void onReady() {
    int total = 0;
    int sealed;
    do {
      sealed = sealBatch();
      total += sealed;
    } while (sealed == BATCH);
    if (total > 0) {
      LOG.info("sealed legacy review body metrics rows={}", total);
    }
  }

  /** Seals one batch and returns how many rows were examined. */
  int sealBatch() {
    List<Legacy> rows =
        jdbc.sql(
                "SELECT id, height_cm, weight_kg FROM review"
                    + " WHERE height_cm IS NOT NULL OR weight_kg IS NOT NULL ORDER BY id LIMIT :n")
            .param("n", BATCH)
            .query(
                (rs, rowNum) ->
                    new Legacy(
                        rs.getLong("id"),
                        rs.getObject("height_cm", Integer.class),
                        rs.getObject("weight_kg", Integer.class)))
            .list();
    rows.forEach(this::seal);
    return rows.size();
  }

  private void seal(Legacy row) {
    jdbc.sql(
            """
            UPDATE review SET height_enc = :height, weight_enc = :weight,
                   height_band = :heightBand, weight_band = :weightBand,
                   height_cm = NULL, weight_kg = NULL
             WHERE id = :id AND height_cm IS NOT DISTINCT FROM :oldHeight
               AND weight_kg IS NOT DISTINCT FROM :oldWeight\
            """)
        .param("id", row.id())
        .param("height", metrics.seal(row.heightCm()))
        .param("weight", metrics.seal(row.weightKg()))
        .param("heightBand", BodyMetricCipher.band(row.heightCm()))
        .param("weightBand", BodyMetricCipher.band(row.weightKg()))
        .param("oldHeight", row.heightCm())
        .param("oldWeight", row.weightKg())
        .update();
  }

  record Legacy(long id, Integer heightCm, Integer weightKg) {}
}
