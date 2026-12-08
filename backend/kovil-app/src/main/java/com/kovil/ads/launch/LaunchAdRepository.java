package com.kovil.ads.launch;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class LaunchAdRepository {

  private static final String ACTIVE_SQL =
      """
      SELECT id, media_kind, media_url, cta_deep_link, locales, platforms, audience,
             priority, min_app_version, starts_at, ends_at
        FROM app_launch_ad
       WHERE status = 'ACTIVE' AND ends_at > now()
       ORDER BY created_at
      """;

  private final JdbcClient jdbc;

  LaunchAdRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<LaunchAd> findActive() {
    return jdbc.sql(ACTIVE_SQL).query((rs, n) -> toAd(rs)).list();
  }

  int countImpressionsSince(String deviceId, Instant since) {
    return jdbc.sql(
            """
            SELECT count(*) FROM app_launch_event
             WHERE device_id = CAST(:device AS uuid) AND kind = 'IMPRESSION' AND occurred_at >= :since
            """)
        .param("device", deviceId)
        .param("since", java.sql.Timestamp.from(since))
        .query(Integer.class)
        .single();
  }

  /** Returns false when the creative does not exist, so the caller can answer 404. */
  boolean recordEvent(UUID adId, String deviceId, String kind) {
    int rows =
        jdbc.sql(
                """
                INSERT INTO app_launch_event (ad_id, device_id, kind)
                SELECT :ad, CAST(:device AS uuid), :kind
                 WHERE EXISTS (SELECT 1 FROM app_launch_ad WHERE id = :ad)
                """)
            .param("ad", adId)
            .param("device", deviceId)
            .param("kind", kind)
            .update();
    return rows == 1;
  }

  private static LaunchAd toAd(ResultSet rs) throws SQLException {
    return new LaunchAd(
        rs.getObject("id", UUID.class),
        rs.getString("media_kind"),
        rs.getString("media_url"),
        rs.getString("cta_deep_link"),
        toSet(rs.getArray("locales")),
        toSet(rs.getArray("platforms")),
        rs.getString("audience"),
        rs.getInt("priority"),
        rs.getString("min_app_version"),
        rs.getTimestamp("starts_at").toInstant(),
        rs.getTimestamp("ends_at").toInstant());
  }

  private static Set<String> toSet(Array array) throws SQLException {
    return Set.copyOf(Arrays.asList((String[]) array.getArray()));
  }
}
