package com.kovil.system.fx;

import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** fx_rates: one feed row per currency, replaced on each daily refresh. */
@Repository
class FxRateRepository {

  static final String SOURCE = "FRANKFURTER";

  private final JdbcClient jdbc;

  FxRateRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void upsert(String currency, long rateMicro, LocalDate asOf) {
    jdbc.sql(
            """
            INSERT INTO fx_rates (currency, rate_micro, as_of, fetched_at, source)
            VALUES (:c, :r, :asOf, now(), :src)
            ON CONFLICT (currency) DO UPDATE
              SET rate_micro = EXCLUDED.rate_micro, as_of = EXCLUDED.as_of,
                  fetched_at = EXCLUDED.fetched_at, source = EXCLUDED.source
            """)
        .param("c", currency)
        .param("r", rateMicro)
        .param("asOf", asOf)
        .param("src", SOURCE)
        .update();
  }

  List<FxFeedRow> feedRows() {
    return jdbc.sql("SELECT currency, rate_micro, as_of FROM fx_rates WHERE source = :src")
        .param("src", SOURCE)
        .query(
            (rs, n) ->
                new FxFeedRow(
                    rs.getString("currency"),
                    rs.getLong("rate_micro"),
                    rs.getObject("as_of", LocalDate.class)))
        .list();
  }
}
