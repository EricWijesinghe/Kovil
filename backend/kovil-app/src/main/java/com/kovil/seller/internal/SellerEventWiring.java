package com.kovil.seller.internal;

import com.kovil.seller.api.SellerRequestSubmitted;
import com.kovil.shared.events.ExternalConsumer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the seller consumer group. Must match the {@code kovil.events.sqs.queues.seller} key.
 */
@Configuration
class SellerEventWiring {

  static final String CONSUMER = "seller";

  // shortcut: review fan-out not built, handler is a no-op until the admin review queue exists
  @Bean
  ExternalConsumer sellerConsumer() {
    return ExternalConsumer.builder(CONSUMER).on(SellerRequestSubmitted.class, event -> {}).build();
  }
}
