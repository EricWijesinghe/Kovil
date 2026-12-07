package com.kovil.notify.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * {@code notification_preference}: one row per user, created on first read with schema defaults.
 */
@Repository
class PreferenceRepository {

  private final JdbcClient jdbc;

  PreferenceRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Preferences get(long userId) {
    jdbc.sql(
            "INSERT INTO notification_preference (user_id) VALUES (:userId) ON CONFLICT DO NOTHING")
        .param("userId", userId)
        .update();
    return jdbc.sql(
            """
            SELECT service_push, service_sms, service_email,
                   marketing_push, marketing_sms, marketing_email
            FROM notification_preference WHERE user_id = :userId
            """)
        .param("userId", userId)
        .query(
            (rs, row) ->
                new Preferences(
                    new Preferences.Toggles(
                        rs.getBoolean("service_push"),
                        rs.getBoolean("service_sms"),
                        rs.getBoolean("service_email")),
                    new Preferences.Toggles(
                        rs.getBoolean("marketing_push"),
                        rs.getBoolean("marketing_sms"),
                        rs.getBoolean("marketing_email"))))
        .single();
  }

  void save(long userId, Preferences prefs) {
    jdbc.sql(
            """
            UPDATE notification_preference SET
              service_push = :sp, service_sms = :ss, service_email = :se,
              marketing_push = :mp, marketing_sms = :ms, marketing_email = :me, updated_at = now()
            WHERE user_id = :userId
            """)
        .param("sp", prefs.service().push())
        .param("ss", prefs.service().sms())
        .param("se", prefs.service().email())
        .param("mp", prefs.marketing().push())
        .param("ms", prefs.marketing().sms())
        .param("me", prefs.marketing().email())
        .param("userId", userId)
        .update();
  }
}
