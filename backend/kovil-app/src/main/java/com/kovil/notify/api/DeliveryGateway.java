package com.kovil.notify.api;

/**
 * Port: one implementation per channel. Adapters live beside their provider (SOLAPI, SES, Expo).
 */
public interface DeliveryGateway {

  NotifyChannel channel();

  /**
   * Returns the provider message id. Throws {@link DeliveryException} when the provider rejects.
   */
  String send(Outbound message);
}
