package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.EmailTemplateKey;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import com.kovil.notify.internal.DeviceTokenRepository.DeviceToken;
import com.kovil.notify.internal.email.EmailRenderer;
import com.kovil.system.api.IntegrationCredentials;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Resolves the address for one channel and hands the rendered message to its gateway. */
@Component
class ChannelSender {

  private final Map<NotifyChannel, DeliveryGateway> gateways;
  private final DeviceTokenRepository devices;
  private final AlimtalkTemplates alimtalk;
  private final IntegrationCredentials credentials;
  private final EmailRenderer emails;
  private final EmailSuppressionRepository suppressions;
  private final UnsubscribeTokens unsubscribe;
  private final WebPushFanout webPush;

  ChannelSender(
      List<DeliveryGateway> gateways,
      DeviceTokenRepository devices,
      AlimtalkTemplates alimtalk,
      IntegrationCredentials credentials,
      EmailRenderer emails,
      EmailSuppressionRepository suppressions,
      UnsubscribeTokens unsubscribe,
      WebPushFanout webPush) {
    this.gateways =
        gateways.stream().collect(Collectors.toMap(DeliveryGateway::channel, Function.identity()));
    this.devices = devices;
    this.alimtalk = alimtalk;
    this.credentials = credentials;
    this.emails = emails;
    this.suppressions = suppressions;
    this.unsubscribe = unsubscribe;
    this.webPush = webPush;
  }

  /**
   * Returns the provider id. Throws {@link DeliveryException} so the dispatcher can fall through.
   */
  String send(
      NotifyChannel channel, QueuedMessage message, Recipient to, TemplateCatalog.Rendered text) {
    return send(channel, message, to, text, false);
  }

  /** {@code afterAlimtalk}: AlimTalk was tried and failed, so email adds the app install guide. */
  String send(
      NotifyChannel channel,
      QueuedMessage message,
      Recipient to,
      TemplateCatalog.Rendered text,
      boolean afterAlimtalk) {
    return switch (channel) {
      case PUSH -> sendPush(message.userId(), text);
      case ALIMTALK -> sendAlimtalk(message, to, text);
      case EMAIL -> sendEmail(message, to, text, afterAlimtalk);
      case SMS -> deliver(Outbound.plain(channel, address(to, channel), text.title(), text.body()));
    };
  }

  /**
   * Suppressed addresses fail fast so the chain moves on. Templated mail gets HTML; MARKETING mail
   * always carries a signed unsubscribe link (RFC 8058 header and footer).
   */
  private String sendEmail(
      QueuedMessage message, Recipient to, TemplateCatalog.Rendered text, boolean afterAlimtalk) {
    String address = address(to, NotifyChannel.EMAIL);
    if (suppressions.isSuppressed(address)) {
      throw new DeliveryException("address suppressed");
    }
    boolean marketing = message.category() == NotifyCategory.MARKETING;
    String link = marketing ? unsubscribe.link(message.userId()) : null;
    Optional<EmailTemplateKey> key = EmailTemplateKey.from(message.templateKey());
    if (key.isEmpty()) {
      String body = text.body();
      if (afterAlimtalk) {
        body = body + "\n\n" + EmailRenderer.installGuide(message.locale());
      }
      return deliver(
          new Outbound(
              NotifyChannel.EMAIL, address, text.title(), body, null, Map.of(), null, link));
    }
    EmailRenderer.Rendered mail =
        emails.render(key.get(), message.locale(), message.variables(), link, afterAlimtalk);
    return deliver(
        new Outbound(
            NotifyChannel.EMAIL,
            address,
            mail.subject(),
            mail.text(),
            null,
            Map.of(),
            mail.html(),
            link));
  }

  private String sendAlimtalk(QueuedMessage message, Recipient to, TemplateCatalog.Rendered text) {
    String code =
        credentials
            .alimtalkTemplate(
                TemplateCatalog.language(message.locale()), message.templateKey().name())
            .or(() -> alimtalk.code(message.templateKey(), message.locale()))
            .orElseThrow(() -> new DeliveryException("no alimtalk template for locale"));
    return deliver(
        new Outbound(
            NotifyChannel.ALIMTALK,
            address(to, NotifyChannel.ALIMTALK),
            text.title(),
            text.body(),
            code,
            message.variables()));
  }

  /** Fans out to every active install. Succeeds if any token is accepted; records each ticket. */
  /**
   * App installs (Expo) and installed PWAs (web push) both count as push. Fails only when the user
   * has neither or every send failed, so the chain falls through to email.
   */
  private String sendPush(long userId, TemplateCatalog.Rendered text) {
    List<DeviceToken> tokens = devices.activeFor(userId);
    List<WebPushSubscriptionRepository.Subscription> web = webPush.targets(userId);
    if (tokens.isEmpty() && web.isEmpty()) {
      throw new DeliveryException("no device token");
    }
    String ticket = null;
    DeliveryException failure = null;
    for (DeviceToken token : tokens) {
      try {
        ticket =
            deliver(
                Outbound.plain(NotifyChannel.PUSH, token.expoToken(), text.title(), text.body()));
        devices.recordTicket(token.id(), ticket);
      } catch (DeliveryException e) {
        failure = e;
      }
    }
    if (!web.isEmpty()) {
      try {
        String webId = webPush.deliver(web, text.title(), text.body());
        ticket = ticket == null ? webId : ticket;
      } catch (DeliveryException e) {
        failure = e;
      }
    }
    if (ticket == null) {
      throw failure;
    }
    return ticket;
  }

  private String deliver(Outbound outbound) {
    DeliveryGateway gateway = gateways.get(outbound.channel());
    if (gateway == null) {
      throw new DeliveryException("no gateway for " + outbound.channel());
    }
    return gateway.send(outbound);
  }

  private static String address(Recipient to, NotifyChannel channel) {
    return to.addressFor(channel)
        .orElseThrow(() -> new DeliveryException(channel + " has no address"));
  }
}
