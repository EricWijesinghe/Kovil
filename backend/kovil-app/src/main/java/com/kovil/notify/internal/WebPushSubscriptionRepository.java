package com.kovil.notify.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * {@code web_push_subscription}: installed-PWA push endpoints. Every user write is scoped by user
 * id.
 */
@Repository
class WebPushSubscriptionRepository {

  record Subscription(long id, String endpoint, String p256dh, String auth) {}

  private final JdbcClient jdbc;

  WebPushSubscriptionRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * Insert or refresh. A live endpoint owned by another account moves only when the caller also
   * holds the same browser keys (the same subscription, e.g. a shared device after logout);
   * otherwise empty.
   */
  Optional<Long> upsert(long userId, String endpoint, String p256dh, String auth, String locale) {
    return jdbc.sql(
            """
            INSERT INTO web_push_subscription (user_id, endpoint, p256dh, auth, locale, last_seen_at)
            VALUES (:userId, :endpoint, :p256dh, :auth, COALESCE(CAST(:locale AS TEXT), 'en'), now())
            ON CONFLICT (endpoint) DO UPDATE SET
              user_id = EXCLUDED.user_id, p256dh = EXCLUDED.p256dh, auth = EXCLUDED.auth,
              locale = EXCLUDED.locale, last_seen_at = now(), revoked_at = NULL
            WHERE web_push_subscription.user_id = EXCLUDED.user_id
               OR web_push_subscription.revoked_at IS NOT NULL
               OR (web_push_subscription.p256dh = EXCLUDED.p256dh
                   AND web_push_subscription.auth = EXCLUDED.auth)
            RETURNING id
            """)
        .param("userId", userId)
        .param("endpoint", endpoint)
        .param("p256dh", p256dh)
        .param("auth", auth)
        .param("locale", locale)
        .query(Long.class)
        .optional();
  }

  /** Idempotent: a missing or foreign id is a no-op. */
  void revoke(long userId, long id) {
    jdbc.sql(
            """
            UPDATE web_push_subscription SET revoked_at = now()
            WHERE id = :id AND user_id = :userId AND revoked_at IS NULL
            """)
        .param("id", id)
        .param("userId", userId)
        .update();
  }

  void revokeById(long id) {
    jdbc.sql("UPDATE web_push_subscription SET revoked_at = now() WHERE id = :id")
        .param("id", id)
        .update();
  }

  List<Subscription> activeFor(long userId) {
    return jdbc.sql(
            """
            SELECT id, endpoint, p256dh, auth FROM web_push_subscription
            WHERE user_id = :userId AND revoked_at IS NULL ORDER BY id
            """)
        .param("userId", userId)
        .query(Subscription.class)
        .list();
  }
}
