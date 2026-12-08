package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.shared.http.OutboundTimeouts;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sesv2.SesV2Client;

/**
 * Turns on the dispatcher and wires the logging fallback per channel. Real adapters replace them.
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(AlimtalkTemplates.class)
class NotifyConfig {

  @Bean
  @ConditionalOnProperty(
      name = "kovil.notify.email.provider",
      havingValue = "local",
      matchIfMissing = true)
  DeliveryGateway localEmailGateway() {
    return new LoggingGateway(NotifyChannel.EMAIL);
  }

  /**
   * Push defaults to fail-closed: an unset provider never reports a fake send. SMS and AlimTalk are
   * SOLAPI adapters that fall back to local or fail-closed themselves (integration.solapi).
   */
  @Bean
  @ConditionalOnProperty(name = "kovil.notify.push.provider", havingValue = "local")
  DeliveryGateway localPushGateway() {
    return new LoggingGateway(NotifyChannel.PUSH);
  }

  @Bean
  @ConditionalOnProperty(
      name = "kovil.notify.push.provider",
      havingValue = "none",
      matchIfMissing = true)
  DeliveryGateway unconfiguredPushGateway() {
    return new UnconfiguredGateway(NotifyChannel.PUSH);
  }

  @Bean
  @Profile("!local")
  HttpClient notifyHttpClient() {
    return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  }

  @Bean
  @Profile("!local")
  SesV2Client otpSesClient(@Value("${kovil.notify.email.region:ap-northeast-2}") String region) {
    return SesV2Client.builder()
        .region(Region.of(region))
        .overrideConfiguration(OutboundTimeouts.sdk(OutboundTimeouts.SDK_ATTEMPT))
        .build();
  }
}
