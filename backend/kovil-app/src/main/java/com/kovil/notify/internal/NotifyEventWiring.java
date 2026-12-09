package com.kovil.notify.internal;

import com.kovil.order.api.OrderDelivered;
import com.kovil.order.api.OrderEvents.OrderCancelled;
import com.kovil.order.api.OrderEvents.OrderPlaced;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.order.api.OrderEvents.ShipmentDelayed;
import com.kovil.payment.api.PaymentEvents.PaymentConfirmed;
import com.kovil.shared.events.ExternalConsumer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Declares the notify consumer group: the events it takes from SQS, mapped to its handlers. */
@Configuration
class NotifyEventWiring {

  /** Must match the {@code kovil.events.sqs.queues.notify} key. */
  static final String CONSUMER = "notify";

  @Bean
  ExternalConsumer notifyConsumer(OrderNotifications notices) {
    return ExternalConsumer.builder(CONSUMER)
        .on(OrderPlaced.class, notices::onOrderPlaced)
        .on(PaymentConfirmed.class, notices::onPaymentConfirmed)
        .on(OrderShipped.class, notices::onOrderShipped)
        .on(OrderDelivered.class, notices::onOrderDelivered)
        .on(ShipmentDelayed.class, notices::onShipmentDelayed)
        .on(OrderCancelled.class, notices::onOrderCancelled)
        .build();
  }
}
