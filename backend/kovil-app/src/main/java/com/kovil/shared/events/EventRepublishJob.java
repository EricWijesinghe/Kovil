package com.kovil.shared.events;

import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Duration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resubmits module-listener publications that never completed (a listener threw, or the node died
 * mid-flight). Modulith republishes only on restart by default, so without this a PaymentConfirmed
 * whose markPaid failed would leave a paid order PENDING_PAYMENT until its reservation lapsed (N1).
 * A transaction-scoped advisory lock keeps one node resubmitting at a time. Listeners must be
 * idempotent, because a resubmitted publication can run again.
 */
// shortcut: IncompleteEventPublications is deprecated for removal in Modulith 2.2; move to
// EventPublicationRegistry.processIncompletePublications when the Modulith upgrade lands.
@Component
@SuppressWarnings("removal")
public class EventRepublishJob {

  /** Younger publications may still be running on another node; leave them alone. */
  static final Duration MIN_AGE = Duration.ofMinutes(2);

  private final IncompleteEventPublications incomplete;
  private final JdbcClient jdbc;

  public EventRepublishJob(IncompleteEventPublications incomplete, JdbcClient jdbc) {
    this.incomplete = incomplete;
    this.jdbc = jdbc;
  }

  @HeartbeatJob("events-republish")
  @Scheduled(fixedDelayString = "${kovil.events.republish-interval:PT1M}")
  @Transactional
  public void resubmitIncomplete() {
    boolean leader =
        jdbc.sql("SELECT pg_try_advisory_xact_lock(hashtext('event_republish'))")
            .query(Boolean.class)
            .single();
    if (leader) {
      incomplete.resubmitIncompletePublicationsOlderThan(MIN_AGE);
    }
  }
}
