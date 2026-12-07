package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Turns on the dispatcher and wires the logging fallback per channel. Real adapters replace them.
 */
@Configuration
@EnableScheduling
class NotifyConfig {

  @Bean
  @ConditionalOnProperty(
      name = "kovil.notify.sms.provider",
      havingValue = "local",
      matchIfMissing = true)
  DeliveryGateway localSmsGateway() {
    return new LoggingGateway(NotifyChannel.SMS);
  }

  @Bean
  @ConditionalOnProperty(
      name = "kovil.notify.email.provider",
      havingValue = "local",
      matchIfMissing = true)
  DeliveryGateway localEmailGateway() {
    return new LoggingGateway(NotifyChannel.EMAIL);
  }

  @Bean
  @ConditionalOnProperty(
      name = "kovil.notify.push.provider",
      havingValue = "local",
      matchIfMissing = true)
  DeliveryGateway localPushGateway() {
    return new LoggingGateway(NotifyChannel.PUSH);
  }
}
