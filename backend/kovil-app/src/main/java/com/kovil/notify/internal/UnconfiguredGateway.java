package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;

/**
 * Fail-closed stand-in for a channel with no provider configured. Every send is a failed attempt.
 */
class UnconfiguredGateway implements DeliveryGateway {

  private final NotifyChannel channel;

  UnconfiguredGateway(NotifyChannel channel) {
    this.channel = channel;
  }

  @Override
  public NotifyChannel channel() {
    return channel;
  }

  @Override
  public String send(Outbound message) {
    throw new DeliveryException("provider not configured");
  }
}
