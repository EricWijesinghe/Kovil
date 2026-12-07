package com.kovil.notify.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.TemplateKey;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** A crash after the provider accepted a message must not produce a second send. */
class NotifyDispatcherDedupeTest {

  private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

  @Test
  void existingAttemptIsNeverSentAgain() {
    NotifyMessageRepository messages = mock(NotifyMessageRepository.class);
    ChannelSender channels = mock(ChannelSender.class);
    PreferenceRepository preferences = mock(PreferenceRepository.class);
    UUID id = UUID.randomUUID();
    when(preferences.get(anyLong()))
        .thenReturn(
            new Preferences(
                new Preferences.Toggles(true, true, true),
                new Preferences.Toggles(true, true, true)));
    when(messages.claimAttempt(any(), any())).thenReturn(false);
    QueuedMessage message =
        new QueuedMessage(
            id, 7L, NotifyCategory.SERVICE, TemplateKey.values()[0], "ko", Map.of(), 0);

    new NotifyDispatcher(
            messages,
            mock(ConsentRegistry.class),
            mock(RecipientDirectory.class),
            preferences,
            channels,
            Clock.fixed(NOW, ZoneOffset.UTC))
        .deliver(message);

    verify(channels, never()).send(any(), any(), any(), any());
    verify(messages)
        .markSent(id, NotifyChannel.PUSH, NotifyDispatcher.UNCONFIRMED_PROVIDER_ID, NOW);
  }
}
