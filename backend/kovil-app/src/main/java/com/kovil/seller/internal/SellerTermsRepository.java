package com.kovil.seller.internal;

import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to seller_terms_consent. Parameterized only. */
@Repository
class SellerTermsRepository {

  /** The stored optional marketing choice and when it last changed. */
  record ConsentRow(boolean marketingOptIn, Instant marketingChangedAt) {}

  private final JdbcClient jdbc;

  SellerTermsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<ConsentRow> find(long userId, String version) {
    return jdbc.sql(
            "SELECT marketing_opt_in, marketing_changed_at FROM seller_terms_consent"
                + " WHERE user_id = :uid AND terms_version = :v")
        .param("uid", userId)
        .param("v", version)
        .query(
            (rs, n) ->
                new ConsentRow(
                    rs.getBoolean("marketing_opt_in"),
                    rs.getTimestamp("marketing_changed_at").toInstant()))
        .optional();
  }

  /**
   * First consent inserts (null marketing stores false). Later calls change marketing only when a
   * value is given and differs, stamping marketing_changed_at; otherwise the row is untouched.
   */
  void upsert(long userId, String version, Boolean marketingOptIn) {
    jdbc.sql(
            """
            INSERT INTO seller_terms_consent (user_id, terms_version, marketing_opt_in)
            VALUES (:uid, :v, COALESCE(CAST(:m AS BOOLEAN), false))
            ON CONFLICT (user_id, terms_version) DO UPDATE
              SET marketing_opt_in = EXCLUDED.marketing_opt_in, marketing_changed_at = now()
              WHERE CAST(:m AS BOOLEAN) IS NOT NULL
                AND seller_terms_consent.marketing_opt_in <> CAST(:m AS BOOLEAN)
            """)
        .param("uid", userId)
        .param("v", version)
        .param("m", marketingOptIn)
        .update();
  }
}
