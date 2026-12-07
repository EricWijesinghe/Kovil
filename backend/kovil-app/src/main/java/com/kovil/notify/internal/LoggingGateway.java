package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Local and test adapter. Logs the channel only; never the recipient or the body. */
class LoggingGateway implements DeliveryGateway {

  private static final Logger LOG = LoggerFactory.getLogger(LoggingGateway.class);

  private final NotifyChannel channel;

  LoggingGateway(NotifyChannel channel) {
    this.channel = channel;
  }

  @Override
  public NotifyChannel channel() {
    return channel;
  }

  @Override
  public String send(Outbound message) {
    LOG.info("notify.sent channel={}", channel);
    return "local-" + UUID.randomUUID();
  }
}
