package com.kovil.console;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finds urgent work that arrived since the last staff alert and advances the cursor in the same
 * transaction, under an advisory lock, so each item is announced once across nodes and restarts.
 * The first run only sets the cursor (no backlog blast).
 */
@Service
public class StaffUrgentAlerts {

  static final String STREAM = "urgent-queues";

  /** Staff roles that work the Manager queues (FINANCE is a bundle under ADMIN). */
  static final List<String> STAFF_ROLES = List.of("STAFF", "FINANCE", "ADMIN", "DEVELOPER");

  private final JdbcClient jdbc;

  public StaffUrgentAlerts(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Transactional
  public Optional<UrgentAlert> collect(Instant now) {
    boolean locked =
        Boolean.TRUE.equals(
            jdbc.sql("SELECT pg_try_advisory_xact_lock(hashtext('staff_alert_cursor'))")
                .query(Boolean.class)
                .single());
    if (!locked) {
      return Optional.empty();
    }
    Optional<Instant> since =
        jdbc.sql("SELECT since FROM staff_alert_cursor WHERE name = :n FOR UPDATE")
            .param("n", STREAM)
            .query(Timestamp.class)
            .optional()
            .map(Timestamp::toInstant);
    Timestamp to = Timestamp.from(now);
    if (since.isEmpty()) {
      jdbc.sql("INSERT INTO staff_alert_cursor (name, since) VALUES (:n, :t)")
          .param("n", STREAM)
          .param("t", to)
          .update();
      return Optional.empty();
    }
    Timestamp from = Timestamp.from(since.get());
    UrgentAlert alert =
        new UrgentAlert(
            countBetween("chat_thread", "delayed_at", from, to),
            countBetween("return_request", "help_requested_at", from, to),
            countBetween("community_report", "created_at", from, to));
    jdbc.sql("UPDATE staff_alert_cursor SET since = :t WHERE name = :n")
        .param("n", STREAM)
        .param("t", to)
        .update();
    return alert.nonEmpty();
  }

  /** Active users holding a Manager role. */
  @Transactional(readOnly = true)
  public List<Long> recipients() {
    return jdbc.sql(
            """
            SELECT DISTINCT ur.user_id FROM user_role ur
            JOIN users u ON u.id = ur.user_id
            WHERE ur.role IN (:roles) AND u.status = 'ACTIVE'
            """)
        .param("roles", STAFF_ROLES)
        .query(Long.class)
        .list();
  }

  // Table and column names are constants from this class, never input.
  private long countBetween(String table, String column, Timestamp from, Timestamp to) {
    return jdbc.sql(
            "SELECT count(*) FROM "
                + table
                + " WHERE "
                + column
                + " >= :from AND "
                + column
                + " < :to")
        .param("from", from)
        .param("to", to)
        .query(Long.class)
        .single();
  }
}
