package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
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
  private final Map<NotifyChannel, DeliveryGateway> gateways;
  private final Clock clock;

  NotifyDispatcher(
      NotifyMessageRepository messages,
      ConsentRegistry consents,
      RecipientDirectory recipients,
      PreferenceRepository preferences,
      List<DeliveryGateway> gateways,
      Clock clock) {
    this.messages = messages;
    this.consents = consents;
    this.recipients = recipients;
    this.preferences = preferences;
    this.gateways =
        gateways.stream().collect(Collectors.toMap(DeliveryGateway::channel, Function.identity()));
    this.clock = clock;
  }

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
    for (NotifyChannel channel : chain) {
      Optional<String> address = to.addressFor(channel);
      if (address.isEmpty()) {
        lastError = channel + " has no address";
        continue;
      }
      try {
        Outbound outbound = new Outbound(channel, address.get(), text.title(), text.body());
        String providerId = gateways.get(channel).send(outbound);
        messages.markSent(message.id(), channel, providerId, now);
        return;
      } catch (DeliveryException e) {
        lastError = channel + ": " + e.getMessage();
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
