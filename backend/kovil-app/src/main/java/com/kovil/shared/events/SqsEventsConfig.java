package com.kovil.shared.events;

import com.kovil.shared.http.OutboundTimeouts;
import java.net.URI;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

/** SQS client, created only on the worker role; the API only writes the outbox. */
@Configuration
@EnableConfigurationProperties(SqsEventsProperties.class)
class SqsEventsConfig {

  @Bean(destroyMethod = "close")
  @ConditionalOnProperty(
      name = {"kovil.events.sqs.enabled", "kovil.events.sqs.worker-enabled"},
      havingValue = "true")
  SqsClient sqsClient(SqsEventsProperties props) {
    var builder =
        SqsClient.builder()
            .region(Region.of(props.region()))
            .overrideConfiguration(OutboundTimeouts.sdk(OutboundTimeouts.SDK_ATTEMPT));
    if (props.endpoint() != null) {
      builder.endpointOverride(URI.create(props.endpoint()));
    }
    return builder.build();
  }
}
