package com.kovil.system.health;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.shared.events.SqsEventsProperties;
import com.kovil.system.health.HealthChecks.Result;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesResponse;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlResponse;

class SqsQueueProbeTest {

  private static final String MAIN_URL = "https://sqs/111/events-main";
  private static final String DLQ_URL = "https://sqs/111/events-main-dlq";
  private static final String REDRIVE =
      "{\"deadLetterTargetArn\":\"arn:aws:sqs:ap-northeast-2:111:events-main-dlq\",\"maxReceiveCount\":5}";

  private static ObjectProvider<SqsClient> providing(SqsClient client) {
    @SuppressWarnings("unchecked")
    ObjectProvider<SqsClient> provider = mock(ObjectProvider.class);
    when(provider.getIfAvailable()).thenReturn(client);
    return provider;
  }

  private static SqsEventsProperties props(boolean enabled) {
    return new SqsEventsProperties(enabled, true, null, null, Map.of("main", MAIN_URL));
  }

  @Test
  void disabledSqsIsUnmeasuredNotGreen() {
    var probe = new SqsQueueProbe(providing(null), props(false));

    assertThat(probe.probe()).extracting(Result::status).containsExactly(HealthChecks.UNMEASURED);
  }

  @Test
  void apiRoleWithoutClientIsUnmeasured() {
    var probe = new SqsQueueProbe(providing(null), props(true));

    assertThat(probe.probe()).extracting(Result::status).containsExactly(HealthChecks.UNMEASURED);
  }

  @Test
  void reportsVisibleDepthAndEmptyDeadLetterQueue() {
    SqsClient sqs = mock(SqsClient.class);
    when(sqs.getQueueAttributes(any(GetQueueAttributesRequest.class)))
        .thenReturn(attributes("12", REDRIVE), attributes("0", null));
    when(sqs.getQueueUrl(any(GetQueueUrlRequest.class)))
        .thenReturn(GetQueueUrlResponse.builder().queueUrl(DLQ_URL).build());

    List<Result> rows = new SqsQueueProbe(providing(sqs), props(true)).probe();

    assertThat(rows)
        .extracting(Result::id, Result::status)
        .containsExactly(
            org.assertj.core.groups.Tuple.tuple("sqs.main", HealthChecks.OK),
            org.assertj.core.groups.Tuple.tuple("sqs.main.dlq", HealthChecks.OK));
  }

  @Test
  void nonEmptyDeadLetterQueueFailsItsRow() {
    SqsClient sqs = mock(SqsClient.class);
    when(sqs.getQueueAttributes(any(GetQueueAttributesRequest.class)))
        .thenReturn(attributes("0", REDRIVE), attributes("3", null));
    when(sqs.getQueueUrl(any(GetQueueUrlRequest.class)))
        .thenReturn(GetQueueUrlResponse.builder().queueUrl(DLQ_URL).build());

    List<Result> rows = new SqsQueueProbe(providing(sqs), props(true)).probe();

    assertThat(rows.get(1).status()).isEqualTo(HealthChecks.FAILED);
    assertThat(rows.get(1).detail()).isEqualTo("3 dead-lettered");
  }

  @Test
  void sdkFailureFailsOnlyThatQueue() {
    SqsClient sqs = mock(SqsClient.class);
    when(sqs.getQueueAttributes(any(GetQueueAttributesRequest.class)))
        .thenThrow(new IllegalStateException("down"));

    List<Result> rows = new SqsQueueProbe(providing(sqs), props(true)).probe();

    assertThat(rows).hasSize(1);
    assertThat(rows.get(0).id()).isEqualTo("sqs.main");
    assertThat(rows.get(0).status()).isEqualTo(HealthChecks.FAILED);
  }

  private static GetQueueAttributesResponse attributes(String visible, String redrive) {
    var map = new java.util.HashMap<String, String>();
    map.put("ApproximateNumberOfMessages", visible);
    if (redrive != null) {
      map.put("RedrivePolicy", redrive);
    }
    return GetQueueAttributesResponse.builder().attributesWithStrings(map).build();
  }
}
