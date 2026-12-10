package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.media.api.MediaApi;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.translation.api.TranslationApi;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class ChatAdminReplyTest {

  private static final long BUYER = 10L;
  private static final long SELLER = 20L;
  private static final long STAFF = 99L;
  private static final Instant AT = Instant.parse("2026-12-09T01:00:00Z");

  private final UUID threadId = UUID.randomUUID();
  private final Actor staff = new Actor(STAFF, Set.of(Role.ADMIN));
  private final ChatRepository repo = mock(ChatRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final ChatService service =
      new ChatService(repo, events, mock(MediaApi.class), mock(TranslationApi.class), audit);

  @Test
  void adminReplyIsFlaggedNotEventedAndAudited() {
    when(repo.isDelayed(threadId)).thenReturn(true);
    when(repo.insertMessage(any(), eq(threadId), eq(STAFF), eq("확인했어요"), eq(true))).thenReturn(AT);

    MessageView view = service.adminReply(staff, threadId, "  확인했어요  ");

    assertThat(view.fromAdmin()).isTrue();
    assertThat(view.body()).isEqualTo("확인했어요");
    verify(events, never()).publishEvent(any());
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo(ChatService.ADMIN_REPLY_ACTION);
    assertThat(event.getValue().actorId()).isEqualTo(STAFF);
    assertThat(event.getValue().targetId()).isEqualTo(threadId.toString());
  }

  @Test
  void blankAdminReplyIsRejectedBeforeAnyWrite() {
    when(repo.isDelayed(threadId)).thenReturn(true);

    assertThatThrownBy(() -> service.adminReply(staff, threadId, "   "))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertMessage(any(), any(), anyLong(), any(), anyBoolean());
    verify(audit, never()).append(any());
  }

  @Test
  void notEscalatedThreadIsNotFoundWithoutAudit() {
    when(repo.isDelayed(threadId)).thenReturn(false);

    assertThatThrownBy(() -> service.adminReply(staff, threadId, "확인"))
        .isInstanceOf(ApiException.class);
    verify(audit, never()).append(any());
  }

  @Test
  void participantNeverSeesStaffIdOnAStaffReply() {
    when(repo.findThread(threadId))
        .thenReturn(Optional.of(new ChatThread(threadId, BUYER, SELLER)));
    when(repo.listMessages(threadId, ChatService.MESSAGE_LIMIT))
        .thenReturn(
            List.of(
                new MessageView(
                    UUID.randomUUID(), threadId, STAFF, "", null, List.of(), AT, true)));

    MessageView seen = service.listMessages(BUYER, threadId, "ko").get(0);

    assertThat(seen.senderId()).isEqualTo(ChatService.STAFF_READER_ID);
    assertThat(seen.fromAdmin()).isTrue();
  }
}
