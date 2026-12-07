package com.kovil.shared.events;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.events.IncompleteEventPublications;

@SuppressWarnings("removal") // see EventRepublishJob: deprecated Modulith API
class EventRepublishJobTest {

  @Test
  void leaderResubmitsPublicationsOlderThanMinAge() {
    JdbcClient jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
    when(jdbc.sql(anyString()).query(Boolean.class).single()).thenReturn(true);
    IncompleteEventPublications incomplete = mock(IncompleteEventPublications.class);

    new EventRepublishJob(incomplete, jdbc).resubmitIncomplete();

    verify(incomplete).resubmitIncompletePublicationsOlderThan(EventRepublishJob.MIN_AGE);
  }

  @Test
  void nonLeaderNodeDoesNotResubmit() {
    JdbcClient jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
    when(jdbc.sql(anyString()).query(Boolean.class).single()).thenReturn(false);
    IncompleteEventPublications incomplete = mock(IncompleteEventPublications.class);

    new EventRepublishJob(incomplete, jdbc).resubmitIncomplete();

    verify(incomplete, never()).resubmitIncompletePublicationsOlderThan(EventRepublishJob.MIN_AGE);
  }
}
