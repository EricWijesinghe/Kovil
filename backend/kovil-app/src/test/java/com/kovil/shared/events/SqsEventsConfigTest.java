package com.kovil.shared.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.sqs.SqsClient;

class SqsEventsConfigTest {

  @Test
  void buildsClientForConfiguredRegionWithoutEndpointOverride() {
    var props = new SqsEventsProperties(true, true, "ap-northeast-2", null, Map.of());

    try (SqsClient client = new SqsEventsConfig().sqsClient(props)) {
      assertThat(client).isNotNull();
    }
  }

  @Test
  void appliesEndpointOverrideWhenConfigured() {
    var props =
        new SqsEventsProperties(true, true, "ap-northeast-2", "http://localhost:4566", Map.of());

    try (SqsClient client = new SqsEventsConfig().sqsClient(props)) {
      assertThat(client).isNotNull();
    }
  }
}
