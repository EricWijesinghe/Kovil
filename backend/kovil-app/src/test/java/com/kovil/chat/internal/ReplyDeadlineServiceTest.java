package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.chat.api.BusinessCalendar;
import com.kovil.chat.api.ChatEvents.MessageSent;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReplyDeadlineServiceTest {

  private static final UUID THREAD = UUID.randomUUID();
  private static final long BUYER = 10L;
  private static final long SELLER = 20L;
  private static final BusinessCalendar CALENDAR =
      new BusinessCalendar(
          ZoneId.of("Asia/Seoul"), LocalTime.of(9, 0), LocalTime.of(18, 0), Set.of());

  private ReplyDeadlineRepository repo;
  private ReplyDeadlineService service;
  private NotifyApi notify;

  @BeforeEach
  void setUp() {
    repo = mock(ReplyDeadlineRepository.class);
    notify = mock(NotifyApi.class);
    service = new ReplyDeadlineService(repo, CALENDAR, 24, notify);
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
    when(repo.markBreached(now)).thenReturn(List.of(breach(BUYER), breach(BUYER), breach(7L)));
    assertThat(service.escalateBreaches(now)).isEqualTo(3);
  }

  @Test
  void breachNotifiesEachBuyerWithServiceNotice() {
    Instant now = Instant.parse("2026-12-10T00:00:00Z");
    when(repo.markBreached(now)).thenReturn(List.of(breach(BUYER), breach(7L)));

    service.escalateBreaches(now);

    verify(notify, times(2))
        .enqueue(
            eq(SELLER), eq(NotifyCategory.SERVICE), eq(TemplateKey.SELLER_REPLY_OVERDUE), any());

    verify(notify).enqueue(BUYER, NotifyCategory.SERVICE, TemplateKey.CHAT_ESCALATED, Map.of());
    verify(notify).enqueue(7L, NotifyCategory.SERVICE, TemplateKey.CHAT_ESCALATED, Map.of());
  }

  @Test
  void noBreachNoNotice() {
    Instant now = Instant.parse("2026-12-10T00:00:00Z");
    when(repo.markBreached(now)).thenReturn(List.of());

    assertThat(service.escalateBreaches(now)).isZero();
    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
  }

  private static ReplyDeadlineRepository.Breach breach(long buyerId) {
    return new ReplyDeadlineRepository.Breach(THREAD, buyerId, SELLER);
  }
}
