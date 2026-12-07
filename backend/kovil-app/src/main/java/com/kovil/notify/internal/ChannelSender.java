package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import com.kovil.notify.internal.DeviceTokenRepository.DeviceToken;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Resolves the address for one channel and hands the rendered message to its gateway. */
@Component
class ChannelSender {

  private final Map<NotifyChannel, DeliveryGateway> gateways;
  private final DeviceTokenRepository devices;
  private final AlimtalkTemplates alimtalk;

  ChannelSender(
      List<DeliveryGateway> gateways, DeviceTokenRepository devices, AlimtalkTemplates alimtalk) {
    this.gateways =
        gateways.stream().collect(Collectors.toMap(DeliveryGateway::channel, Function.identity()));
    this.devices = devices;
    this.alimtalk = alimtalk;
  }

  /**
   * Returns the provider id. Throws {@link DeliveryException} so the dispatcher can fall through.
   */
  String send(
      NotifyChannel channel, QueuedMessage message, Recipient to, TemplateCatalog.Rendered text) {
    return switch (channel) {
      case PUSH -> sendPush(message.userId(), text);
      case ALIMTALK -> sendAlimtalk(message, to, text);
      case SMS, EMAIL ->
          deliver(Outbound.plain(channel, address(to, channel), text.title(), text.body()));
    };
  }

  private String sendAlimtalk(QueuedMessage message, Recipient to, TemplateCatalog.Rendered text) {
    String code =
        alimtalk
            .code(message.templateKey(), message.locale())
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
  private String sendPush(long userId, TemplateCatalog.Rendered text) {
    List<DeviceToken> tokens = devices.activeFor(userId);
    if (tokens.isEmpty()) {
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
