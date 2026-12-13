package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.InboxPost;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A switched-off kind must suppress both the in-app post and the queued send. */
class KindPreferenceSuppressionTest {

  private static final long USER = 7L;

  @Test
  void disabledKindIsNotEnabled() {
    KindPreferenceRepository repository = mock(KindPreferenceRepository.class);
    when(repository.disabledKinds(USER)).thenReturn(Set.of(InboxKind.CHAT));
    KindPreferenceService service = new KindPreferenceService(repository);

    assertThat(service.enabled(USER, InboxKind.CHAT)).isFalse();
    assertThat(service.enabled(USER, InboxKind.ORDER)).isTrue();
  }

  @Test
  void inboxPostIsSuppressedWhenKindDisabled() {
    InboxRepository inbox = mock(InboxRepository.class);
    ConsentRegistry consents = mock(ConsentRegistry.class);
    KindPreferenceService kinds = mock(KindPreferenceService.class);
    when(kinds.enabled(USER, InboxKind.CHAT)).thenReturn(false);
    InboxService service = new InboxService(inbox, consents, (publicId) -> Optional.empty(), kinds);

    boolean posted = service.post(new InboxPost(USER, InboxKind.CHAT, "New message", "", "/chat"));

    assertThat(posted).isFalse();
    verify(inbox, never()).insert(any(), anyLong(), any(), any(), any(), any());
  }

  @Test
  void enqueueIsSuppressedWhenKindDisabled() {
    NotifyMessageRepository messages = mock(NotifyMessageRepository.class);
    ConsentRegistry consents = mock(ConsentRegistry.class);
    RecipientDirectory recipients = mock(RecipientDirectory.class);
    InboxService inbox = mock(InboxService.class);
    KindPreferenceService kinds = mock(KindPreferenceService.class);
    when(kinds.enabled(eq(USER), eq(InboxKind.ORDER))).thenReturn(false);
    NotifyService service = new NotifyService(messages, consents, recipients, inbox, kinds);

    boolean queued =
        service.enqueue(USER, NotifyCategory.SERVICE, TemplateKey.ORDER_SHIPPED, Map.of());

    assertThat(queued).isFalse();
    verify(messages, never()).insert(any());
    verify(inbox, never()).postFromTemplate(anyLong(), any(), any(), any());
  }
}
