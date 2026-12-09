package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Polls the queue, walks the channel chain, retries with backoff, and dead-letters after six tries.
 */
@Component
class NotifyDispatcher {

  static final int BATCH_SIZE = 100;
  static final int MAX_ATTEMPTS = 6;
  static final Duration LEASE = Duration.ofMinutes(5);
  static final int BACKOFF_BASE_MINUTES = 1;

  private final NotifyMessageRepository messages;
  private final ConsentRegistry consents;
  private final RecipientDirectory recipients;
  private final PreferenceRepository preferences;
  private final ChannelSender channels;
  private final Clock clock;

  NotifyDispatcher(
      NotifyMessageRepository messages,
      ConsentRegistry consents,
      RecipientDirectory recipients,
      PreferenceRepository preferences,
      ChannelSender channels,
      Clock clock) {
    this.messages = messages;
    this.consents = consents;
    this.recipients = recipients;
    this.preferences = preferences;
    this.channels = channels;
    this.clock = clock;
  }

  /** Provider id recorded when a crash hid the real one. Delivery is at-most-once for that case. */
  static final String UNCONFIRMED_PROVIDER_ID = "UNCONFIRMED";

  @HeartbeatJob("notify-dispatch")
  @Scheduled(fixedDelayString = "${kovil.notify.poll-ms:10000}")
  void poll() {
    Instant now = clock.instant();
    messages.claimDue(now, now.plus(LEASE), BATCH_SIZE).forEach(this::deliver);
  }

  void deliver(QueuedMessage message) {
    Instant now = clock.instant();
    if (message.category() == NotifyCategory.MARKETING) {
      if (!consents.marketingGranted(message.userId())) {
        messages.markFinal(
            message.id(), "FAILED", message.attempts(), "marketing consent withdrawn");
        return;
      }
      Optional<Instant> resume = QuietHoursPolicy.nextAllowed(now);
      if (resume.isPresent()) {
        messages.reschedule(message.id(), resume.get());
        return;
      }
    }
    sendFirstAccepted(message, now);
  }

  private void sendFirstAccepted(QueuedMessage message, Instant now) {
    Recipient to = recipients.find(message.userId());
    TemplateCatalog.Rendered text =
        TemplateCatalog.render(message.templateKey(), message.locale(), message.variables());
    List<NotifyChannel> chain =
        ChannelRouter.chain(message.category(), preferences.get(message.userId()));
    String lastError = "no channel enabled";
    boolean alimtalkFailed = false;
    for (NotifyChannel channel : chain) {
      if (!messages.claimAttempt(message.id(), channel)) {
        // An earlier node sent on this channel and died before recording it. Resending would
        // duplicate
        // the message, so the row is closed as sent with the provider id unknown.
        messages.markSent(message.id(), channel, UNCONFIRMED_PROVIDER_ID, now);
        return;
      }
      try {
        String providerId = channels.send(channel, message, to, text, alimtalkFailed);
        messages.markSent(message.id(), channel, providerId, now);
        return;
      } catch (DeliveryException e) {
        messages.releaseAttempt(message.id(), channel);
        alimtalkFailed |= channel == NotifyChannel.ALIMTALK;
        lastError = channel + ": " + e.getMessage();
      } catch (RuntimeException e) {
        messages.releaseAttempt(message.id(), channel);
        throw e;
      }
    }
    recordFailure(message, lastError, now);
  }

  private void recordFailure(QueuedMessage message, String error, Instant now) {
    int attempts = message.attempts() + 1;
    if (attempts >= MAX_ATTEMPTS) {
      messages.markFinal(message.id(), "DLQ", attempts, error);
      return;
    }
    Duration backoff = Duration.ofMinutes((long) BACKOFF_BASE_MINUTES << attempts);
    messages.markRetry(message.id(), attempts, now.plus(backoff), error);
  }
}
