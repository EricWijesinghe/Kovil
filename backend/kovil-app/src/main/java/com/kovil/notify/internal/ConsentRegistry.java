package com.kovil.notify.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 광고성 정보 수신 동의 (MARKETING) and service-notice consent history. Each grant or withdrawal is a
 * timestamped row in {@code consent}. The users row is locked first so two writes cannot race.
 */
@Component
class ConsentRegistry {

  static final String MARKETING = "MARKETING";

  private final JdbcClient jdbc;

  ConsentRegistry(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  boolean marketingGranted(long userId) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM consent
                           WHERE user_id = :userId AND kind = 'MARKETING' AND withdrawn_at IS NULL)
            """)
        .param("userId", userId)
        .query(Boolean.class)
        .single();
  }

  /**
   * Withdraws any active marketing consent, then records a new one when {@code granted}. A
   * withdrawal with nothing active still writes a row, so the refusal has evidence and a timestamp.
   */
  @Transactional
  public void setMarketing(long userId, boolean granted, String version, String channel) {
    lockUser(userId);
    int withdrawn =
        jdbc.sql(
                """
                UPDATE consent SET withdrawn_at = now()
                WHERE user_id = :userId AND kind = 'MARKETING' AND withdrawn_at IS NULL
                """)
            .param("userId", userId)
            .update();
    if (granted) {
      insertMarketing(userId, version, channel, false);
    } else if (withdrawn == 0) {
      insertMarketing(userId, version, channel, true);
    }
    jdbc.sql("UPDATE users SET marketing_opt_in = :granted WHERE id = :userId")
        .param("granted", granted)
        .param("userId", userId)
        .update();
  }

  private void insertMarketing(long userId, String version, String channel, boolean withdrawn) {
    jdbc.sql(
            """
            INSERT INTO consent (user_id, kind, version, channel, withdrawn_at)
            VALUES (:userId, 'MARKETING', :version, :channel,
                    CASE WHEN :withdrawn THEN now() ELSE NULL END)
            """)
        .param("userId", userId)
        .param("version", version)
        .param("channel", channel)
        .param("withdrawn", withdrawn)
        .update();
  }

  List<ConsentRecord> history(long userId) {
    return jdbc.sql(
            """
            SELECT kind, version, channel, granted_at, withdrawn_at FROM consent
            WHERE user_id = :userId ORDER BY granted_at, id
            """)
        .param("userId", userId)
        .query(
            (rs, row) ->
                new ConsentRecord(
                    rs.getString("kind"),
                    rs.getString("version"),
                    rs.getString("channel"),
                    rs.getTimestamp("granted_at").toInstant(),
                    toInstant(rs.getTimestamp("withdrawn_at"))))
        .list();
  }

  private void lockUser(long userId) {
    jdbc.sql("SELECT id FROM users WHERE id = :userId FOR UPDATE")
        .param("userId", userId)
        .query(Long.class)
        .single();
  }

  private static Instant toInstant(Timestamp value) {
    return value == null ? null : value.toInstant();
  }
}
