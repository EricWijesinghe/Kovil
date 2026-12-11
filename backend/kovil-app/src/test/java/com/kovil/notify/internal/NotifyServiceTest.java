package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class NotifyServiceTest {

  private final NotifyMessageRepository messages = mock(NotifyMessageRepository.class);
  private final RecipientDirectory recipients = mock(RecipientDirectory.class);
  private final InboxService inbox = mock(InboxService.class);
  private final NotifyService service =
      new NotifyService(
          messages,
          mock(ConsentRegistry.class),
          recipients,
          inbox,
          mock(KindPreferenceService.class));

  @Test
  void replayedReceiptIsNotQueuedOrPostedTwice() {
    when(recipients.find(7L)).thenReturn(new Recipient(null, "a@example.com", "en"));
    when(messages.insert(any())).thenReturn(false);

    boolean queued =
        service.enqueue(
            7L,
            NotifyCategory.SERVICE,
            TemplateKey.ORDER_RECEIPT,
            Map.of("orderNo", "0190a000-0000-7000-8000-000000000001"));

    assertThat(queued).isFalse();
    verify(inbox, never()).postFromTemplate(anyLong(), any(), any(), any());
  }

  @Test
  void onceKeyedReminderGetsTheSameMessageIdEveryTime() {
    when(recipients.find(7L)).thenReturn(new Recipient(null, "a@example.com", "en"));
    when(messages.insert(any())).thenReturn(true);

    service.enqueueOnce(
        7L, NotifyCategory.SERVICE, TemplateKey.SELLER_SHIP_DEADLINE, Map.of(), "group-1");
    service.enqueueOnce(
        7L, NotifyCategory.SERVICE, TemplateKey.SELLER_SHIP_DEADLINE, Map.of(), "group-1");

    ArgumentCaptor<QueuedMessage> sent = ArgumentCaptor.forClass(QueuedMessage.class);
    verify(messages, times(2)).insert(sent.capture());
    assertThat(sent.getAllValues().get(0).id()).isEqualTo(sent.getAllValues().get(1).id());
  }
}
