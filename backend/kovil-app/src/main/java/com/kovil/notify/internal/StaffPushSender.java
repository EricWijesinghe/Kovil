package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import com.kovil.notify.api.StaffPushApi;
import com.kovil.notify.internal.DeviceTokenRepository.DeviceToken;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** {@link StaffPushApi} over the configured PUSH gateway and the shared device-token registry. */
@Service
class StaffPushSender implements StaffPushApi {

  private static final Logger LOG = LoggerFactory.getLogger(StaffPushSender.class);

  private final DeliveryGateway push;
  private final DeviceTokenRepository devices;

  StaffPushSender(List<DeliveryGateway> gateways, DeviceTokenRepository devices) {
    this.push =
        gateways.stream()
            .filter(g -> g.channel() == NotifyChannel.PUSH)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("no PUSH gateway"));
    this.devices = devices;
  }

  @Override
  public int push(Collection<Long> userIds, String title, String body, Map<String, String> data) {
    Map<String, String> payload = data == null ? Map.of() : Map.copyOf(data);
    int sent = 0;
    for (long userId : userIds) {
      for (DeviceToken token : devices.activeFor(userId)) {
        try {
          String ticket =
              push.send(
                  new Outbound(NotifyChannel.PUSH, token.expoToken(), title, body, null, payload));
          devices.recordTicket(token.id(), ticket);
          sent++;
        } catch (DeliveryException e) {
          // Token id only: the Expo token and the message stay out of logs.
          LOG.warn("staff push failed for device {}: {}", token.id(), e.getMessage());
        }
      }
    }
    return sent;
  }
}
