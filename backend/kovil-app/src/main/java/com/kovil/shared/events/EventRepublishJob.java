package com.kovil.shared.events;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import javax.sql.DataSource;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Resubmits module-listener publications that never completed (a listener threw, or the node died
 * mid-flight). Modulith republishes only on restart by default, so without this a PaymentConfirmed
 * whose markPaid failed would leave a paid order PENDING_PAYMENT until its reservation lapsed (N1).
 * Leadership is a session advisory lock held on its own connection, outside any transaction: a
 * transaction here would hold event_publication row locks while the listeners it re-invokes try to
 * update the same rows (self-deadlock), and that would stall every scheduled job. Listeners must be
 * idempotent, because a resubmitted publication can run again.
 */
// shortcut: IncompleteEventPublications is deprecated for removal in Modulith 2.2; move to
// EventPublicationRegistry.processIncompletePublications when the Modulith upgrade lands.
@Component
@SuppressWarnings("removal")
public class EventRepublishJob {

  /** Younger publications may still be running on another node; leave them alone. */
  static final Duration MIN_AGE = Duration.ofMinutes(2);

  static final String LOCK_KEY_SQL = "hashtext('event_republish')";

  private final IncompleteEventPublications incomplete;
  private final DataSource dataSource;

  public EventRepublishJob(IncompleteEventPublications incomplete, DataSource dataSource) {
    this.incomplete = incomplete;
    this.dataSource = dataSource;
  }

  @HeartbeatJob("events-republish")
  @Scheduled(fixedDelayString = "${kovil.events.republish-interval:PT1M}")
  public void resubmitIncomplete() {
    try (Connection lockConnection = dataSource.getConnection()) {
      if (!tryLeaderLock(lockConnection)) {
        return;
      }
      try {
        incomplete.resubmitIncompletePublicationsOlderThan(MIN_AGE);
      } finally {
        releaseLeaderLock(lockConnection);
      }
    } catch (SQLException e) {
      throw new IllegalStateException("event republish leader lock failed", e);
    }
  }

  private static boolean tryLeaderLock(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement();
        ResultSet rs =
            statement.executeQuery("SELECT pg_try_advisory_lock(" + LOCK_KEY_SQL + ")")) {
      return rs.next() && rs.getBoolean(1);
    }
  }

  private static void releaseLeaderLock(Connection connection) throws SQLException {
    try (Statement statement = connection.createStatement()) {
      statement.execute("SELECT pg_advisory_unlock(" + LOCK_KEY_SQL + ")");
    }
  }
}
