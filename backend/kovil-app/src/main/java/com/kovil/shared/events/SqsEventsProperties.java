package com.kovil.shared.events;

import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * SQS fan-out for Modulith events. Disabled locally (in-process listeners instead). Queue URLs are
 * required per consumer when enabled; a missing one fails startup.
 */
@ConfigurationProperties("kovil.events.sqs")
public record SqsEventsProperties(
    boolean enabled,
    boolean workerEnabled,
    String region,
    String endpoint,
    Map<String, String> queues) {

  static final String DEFAULT_REGION = "ap-northeast-2";

  public SqsEventsProperties {
    region = region == null || region.isBlank() ? DEFAULT_REGION : region;
    endpoint = endpoint == null || endpoint.isBlank() ? null : endpoint;
    queues = queues == null ? Map.of() : Map.copyOf(queues);
  }
}
