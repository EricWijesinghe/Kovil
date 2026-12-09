package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.chat.api.BusinessCalendar;
import com.kovil.chat.api.ChatEvents.MessageSent;
import com.kovil.chat.api.ChatEvents.ResponseDelayed;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ReplyDeadlineServiceTest {

  private static final UUID THREAD = UUID.randomUUID();
  private static final long BUYER = 10L;
  private static final long SELLER = 20L;
  private static final BusinessCalendar CALENDAR =
      new BusinessCalendar(
          ZoneId.of("Asia/Seoul"), LocalTime.of(9, 0), LocalTime.of(18, 0), Set.of());

  private ReplyDeadlineRepository repo;
  private ReplyDeadlineService service;
  private ApplicationEventPublisher events;

  @BeforeEach
  void setUp() {
    repo = mock(ReplyDeadlineRepository.class);
    events = mock(ApplicationEventPublisher.class);
    service = new ReplyDeadlineService(repo, CALENDAR, events, 24);
  }

  @Test
  void buyerMessageSetsDueTwentyFourBusinessHoursLater() {
    // Mon 2026-12-07 10:00 KST -> Wed 2026-12-09 16:00 KST (see BusinessHoursTest).
    Instant sentAt = Instant.parse("2026-12-07T01:00:00Z");
    service.onMessageSent(new MessageSent(THREAD, UUID.randomUUID(), BUYER, SELLER, sentAt));
    verify(repo).applyMessage(eq(THREAD), eq(BUYER), eq(Instant.parse("2026-12-09T07:00:00Z")));
  }

  @Test
  void sellerMessageIsPassedThroughForStopping() {
    Instant sentAt = Instant.parse("2026-12-07T01:00:00Z");
    service.onMessageSent(new MessageSent(THREAD, UUID.randomUUID(), SELLER, BUYER, sentAt));
    verify(repo).applyMessage(eq(THREAD), eq(SELLER), any());
  }

  @Test
  void sweepReportsHowManyThreadsBreached() {
    Instant now = Instant.parse("2026-12-10T00:00:00Z");
    when(repo.markBreached(now))
        .thenReturn(
            List.of(
                new ReplyDeadlineRepository.Breach(THREAD, SELLER, now),
                new ReplyDeadlineRepository.Breach(UUID.randomUUID(), SELLER, now),
                new ReplyDeadlineRepository.Breach(UUID.randomUUID(), 30L, now)));
    assertThat(service.escalateBreaches(now)).isEqualTo(3);
  }

  @Test
  void eachBreachPublishesResponseDelayedForItsSeller() {
    Instant now = Instant.parse("2026-12-10T00:00:00Z");
    when(repo.markBreached(now))
        .thenReturn(List.of(new ReplyDeadlineRepository.Breach(THREAD, SELLER, now)));
    service.escalateBreaches(now);
    verify(events).publishEvent(new ResponseDelayed(THREAD, SELLER, now));
  }
}
