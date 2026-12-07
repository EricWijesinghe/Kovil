package com.kovil.supportassist.internal;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Append-only consent records, one row per user and disclosure version. */
@Repository
class ConsentRepository {

  private final JdbcClient jdbc;

  ConsentRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  boolean exists(long userId, String version) {
    return jdbc.sql(
            """
            SELECT EXISTS (SELECT 1 FROM support_ai_consent
                            WHERE user_id = :user AND version = :version)
            """)
        .param("user", userId)
        .param("version", version)
        .query(Boolean.class)
        .single();
  }

  void insert(long userId, String version) {
    jdbc.sql(
            """
            INSERT INTO support_ai_consent (user_id, version) VALUES (:user, :version)
            ON CONFLICT (user_id, version) DO NOTHING
            """)
        .param("user", userId)
        .param("version", version)
        .update();
  }
}
