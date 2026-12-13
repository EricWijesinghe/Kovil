package com.kovil.notify.internal;

import com.kovil.notify.api.InboxKind;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * {@code notify_kind_preference}: only switched-off kinds matter for reads; enabled is the default.
 */
@Repository
class KindPreferenceRepository {

  private final JdbcClient jdbc;

  KindPreferenceRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Set<InboxKind> disabledKinds(long userId) {
    return jdbc.sql(
            "SELECT kind FROM notify_kind_preference WHERE user_id = :userId AND NOT enabled")
        .param("userId", userId)
        .query((rs, row) -> InboxKind.valueOf(rs.getString("kind")))
        .set();
  }

  void save(long userId, InboxKind kind, boolean enabled) {
    jdbc.sql(
            """
            INSERT INTO notify_kind_preference (user_id, kind, enabled)
            VALUES (:userId, :kind, :enabled)
            ON CONFLICT (user_id, kind) DO UPDATE SET enabled = EXCLUDED.enabled, updated_at = now()
            """)
        .param("userId", userId)
        .param("kind", kind.name())
        .param("enabled", enabled)
        .update();
  }
}
