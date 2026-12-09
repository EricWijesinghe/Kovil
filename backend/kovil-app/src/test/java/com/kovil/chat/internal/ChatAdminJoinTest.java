package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.chat.api.ChatEvents.AdminJoined;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ChatAdminJoinTest {

  private static final UUID THREAD = UUID.randomUUID();
  private static final long BUYER = 10L;
  private static final long SELLER = 20L;
  private static final long ADMIN = 99L;

  private ChatRepository repo;
  private ApplicationEventPublisher events;
  private ChatService service;

  @BeforeEach
  void setUp() {
    repo = mock(ChatRepository.class);
    events = mock(ApplicationEventPublisher.class);
    service = new ChatService(repo, events);
    when(repo.findThread(THREAD)).thenReturn(Optional.of(new ChatThread(THREAD, BUYER, SELLER)));
  }

  @Test
  void firstJoinPublishesAdminJoinedForTheThreadParties() {
    when(repo.joinAdmin(THREAD, ADMIN)).thenReturn(true);

    service.adminJoin(ADMIN, THREAD);

    verify(events).publishEvent(new AdminJoined(THREAD, BUYER, SELLER, ADMIN));
  }

  @Test
  void repeatedJoinChangesNothing() {
    when(repo.joinAdmin(THREAD, ADMIN)).thenReturn(false);

    service.adminJoin(ADMIN, THREAD);

    verify(events, never()).publishEvent(any());
  }

  @Test
  void unknownThreadIsNotFound() {
    when(repo.findThread(THREAD)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.adminJoin(ADMIN, THREAD)).isInstanceOf(ApiException.class);
    verify(repo, never()).joinAdmin(any(), anyLong());
  }

  @Test
  void adminReplyNeedsTheJoin() {
    when(repo.isJoinedAdmin(THREAD, ADMIN)).thenReturn(false);

    assertThatThrownBy(() -> service.sendAsAdmin(ADMIN, THREAD, "hello"))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertMessage(any(), any(), anyLong(), any());
  }

  @Test
  void joinedAdminReplyIsMarkedFromAdminAndSkipsTheReplyClock() {
    when(repo.isJoinedAdmin(THREAD, ADMIN)).thenReturn(true);
    when(repo.insertMessage(any(), eq(THREAD), eq(ADMIN), eq("hello")))
        .thenReturn(Instant.parse("2027-03-09T00:00:00Z"));

    var sent = service.sendAsAdmin(ADMIN, THREAD, "hello");

    assertThat(sent.fromAdmin()).isTrue();
    assertThat(sent.senderId()).isEqualTo(ADMIN);
    verify(events, never()).publishEvent(any());
  }
}
