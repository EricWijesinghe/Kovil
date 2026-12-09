package com.kovil.shared.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.kovil.testing.PostgresIntegrationTest;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.modulith.events.IncompleteEventPublications;

/** Leader lock and resubmit flow against real Postgres. Needs Docker for Testcontainers. */
@SuppressWarnings("removal") // see EventRepublishJob: deprecated Modulith API
class EventRepublishJobIT extends PostgresIntegrationTest {

  private static DataSource dataSource() {
    return new DriverManagerDataSource(
        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
  }

  @Test
  void listenerCanUseAnotherConnectionWhileJobHoldsLeaderLock() throws Exception {
    DataSource ds = dataSource();
    IncompleteEventPublications incomplete = mock(IncompleteEventPublications.class);
    AtomicInteger listenerWrites = new AtomicInteger();
    // Stand-in for a re-invoked listener: writes from another connection while the job runs.
    // Before the fix the job's transaction held row locks here and this write self-deadlocked.
    doAnswer(
            invocation -> {
              try (Connection c = ds.getConnection();
                  Statement s = c.createStatement()) {
                s.execute("SET lock_timeout = '2s'");
                s.execute("SELECT pg_try_advisory_lock(hashtext('event_republish_probe'))");
                listenerWrites.incrementAndGet();
              }
              return null;
            })
        .when(incomplete)
        .resubmitIncompletePublicationsOlderThan(any(Duration.class));

    new EventRepublishJob(incomplete, ds).resubmitIncomplete();

    assertThat(listenerWrites.get()).isOne();
    verify(incomplete).resubmitIncompletePublicationsOlderThan(EventRepublishJob.MIN_AGE);
  }

  @Test
  void failingResubmitReleasesLeaderLockSoNextRunProceeds() {
    DataSource ds = dataSource();
    IncompleteEventPublications incomplete = mock(IncompleteEventPublications.class);
    doThrow(new IllegalStateException("refund failed"))
        .doNothing()
        .when(incomplete)
        .resubmitIncompletePublicationsOlderThan(any(Duration.class));
    EventRepublishJob job = new EventRepublishJob(incomplete, ds);

    assertThatThrownBy(job::resubmitIncomplete).isInstanceOf(IllegalStateException.class);
    job.resubmitIncomplete();

    verify(incomplete, times(2)).resubmitIncompletePublicationsOlderThan(EventRepublishJob.MIN_AGE);
  }

  @Test
  void nodeThatCannotTakeLeaderLockSkipsResubmit() throws Exception {
    DataSource ds = dataSource();
    IncompleteEventPublications incomplete = mock(IncompleteEventPublications.class);
    try (Connection holder = ds.getConnection();
        Statement s = holder.createStatement()) {
      s.execute("SELECT pg_advisory_lock(hashtext('event_republish'))");
      new EventRepublishJob(incomplete, ds).resubmitIncomplete();
      try (ResultSet rs =
          s.executeQuery("SELECT pg_advisory_unlock(hashtext('event_republish'))")) {
        rs.next();
      }
    }

    verify(incomplete, never()).resubmitIncompletePublicationsOlderThan(any(Duration.class));
  }
}
