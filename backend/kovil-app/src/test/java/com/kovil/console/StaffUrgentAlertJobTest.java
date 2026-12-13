package com.kovil.console;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.StaffPushApi;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StaffUrgentAlertJobTest {

  private static final Instant NOW = Instant.parse("2026-12-14T03:00:00Z");
  private final StaffUrgentAlerts alerts = mock(StaffUrgentAlerts.class);
  private final StaffPushApi push = mock(StaffPushApi.class);
  private final StaffUrgentAlertJob job =
      new StaffUrgentAlertJob(alerts, push, Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void pushesNewWorkToStaffWithTheQueueRoute() {
    when(alerts.collect(NOW)).thenReturn(Optional.of(new UrgentAlert(1, 0, 0)));
    when(alerts.recipients()).thenReturn(List.of(5L, 6L));

    job.run();

    verify(push)
        .push(
            eq(List.of(5L, 6L)), eq(UrgentAlert.TITLE), anyString(), eq(Map.of("route", "/chats")));
  }

  @Test
  void quietWhenNothingNew() {
    when(alerts.collect(NOW)).thenReturn(Optional.empty());

    job.run();

    verify(push, never()).push(any(), any(), any(), any());
    verify(alerts, never()).recipients();
  }
}
