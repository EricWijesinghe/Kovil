package com.kovil.recs.internal;

import com.kovil.recs.api.RecoSettingsDtos.Settings;
import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class RecoSettingsRepository {

  private final JdbcClient jdbc;

  RecoSettingsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Settings load() {
    return jdbc.sql(
            """
            SELECT w_preference, w_season, w_newest, w_popularity, explore_ratio,
                   new_product_days, same_seller_consecutive, popularity_cap_pct
              FROM reco_settings WHERE id = 1""")
        .query(
            (rs, n) ->
                new Settings(
                    rs.getBigDecimal("w_preference"),
                    rs.getBigDecimal("w_season"),
                    rs.getBigDecimal("w_newest"),
                    rs.getBigDecimal("w_popularity"),
                    rs.getBigDecimal("explore_ratio"),
                    rs.getInt("new_product_days"),
                    rs.getInt("same_seller_consecutive"),
                    rs.getBigDecimal("popularity_cap_pct")))
        .single();
  }

  void save(Settings s, long actorId, Instant at) {
    jdbc.sql(
            """
            UPDATE reco_settings SET w_preference = :wp, w_season = :ws, w_newest = :wn, w_popularity = :wpop,
                   explore_ratio = :ex, new_product_days = :days, same_seller_consecutive = :same,
                   popularity_cap_pct = :cap, updated_by = :actor, updated_at = :at
             WHERE id = 1""")
        .param("wp", s.wPreference())
        .param("ws", s.wSeason())
        .param("wn", s.wNewest())
        .param("wpop", s.wPopularity())
        .param("ex", s.exploreRatio())
        .param("days", s.newProductDays())
        .param("same", s.sameSellerConsecutive())
        .param("cap", s.popularityCapPct())
        .param("actor", actorId)
        .param("at", Timestamp.from(at))
        .update();
  }
}
