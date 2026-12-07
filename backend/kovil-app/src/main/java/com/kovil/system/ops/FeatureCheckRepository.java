package com.kovil.system.ops;

import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** feature_check ledger (V78). */
@Repository
class FeatureCheckRepository {

  private final JdbcClient jdbc;

  FeatureCheckRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  boolean hasPassed(String key) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM feature_check WHERE key = :k AND ok)")
        .param("k", key)
        .query(Boolean.class)
        .single();
  }

  Instant insert(String key, boolean ok, long actorId) {
    return jdbc.sql(
            "INSERT INTO feature_check (key, ok, actor) VALUES (:k, :ok, :by) RETURNING ran_at")
        .param("k", key)
        .param("ok", ok)
        .param("by", actorId)
        .query((rs, n) -> rs.getTimestamp("ran_at").toInstant())
        .single();
  }
}
