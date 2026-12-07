package com.kovil.system.health;

import static com.kovil.system.health.HealthChecks.FAILED;
import static com.kovil.system.health.HealthChecks.OK;
import static com.kovil.system.health.HealthChecks.UNMEASURED;

import com.kovil.shared.events.SqsEventsProperties;
import com.kovil.system.health.HealthChecks.Result;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;
import tools.jackson.databind.json.JsonMapper;

/**
 * Visible depth per consumer queue and the depth of its dead-letter queue, read from the redrive
 * policy. Only the worker role holds an SQS client; elsewhere the rows are UNMEASURED.
 */
@Component
class SqsQueueProbe {

  private static final String DLQ_SUFFIX = ".dlq";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final ObjectProvider<SqsClient> client;
  private final SqsEventsProperties props;

  SqsQueueProbe(ObjectProvider<SqsClient> client, SqsEventsProperties props) {
    this.client = client;
    this.props = props;
  }

  List<Result> probe() {
    if (!props.enabled()) {
      return List.of(
          new Result("sqs.depth", UNMEASURED, "SQS events disabled in this environment"));
    }
    SqsClient sqs = client.getIfAvailable();
    if (sqs == null) {
      return List.of(new Result("sqs.depth", UNMEASURED, "measured by the worker role only"));
    }
    List<Result> out = new ArrayList<>();
    for (Map.Entry<String, String> queue : props.queues().entrySet()) {
      out.addAll(measure(sqs, queue.getKey(), queue.getValue()));
    }
    return out;
  }

  private List<Result> measure(SqsClient sqs, String consumer, String url) {
    try {
      var attrs = attributes(sqs, url);
      long depth = Long.parseLong(attrs.get(QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES));
      var rows = new ArrayList<Result>();
      rows.add(
          new Result(
              "sqs." + consumer,
              depth > HealthChecks.QUEUE_MAX_DEPTH ? FAILED : OK,
              depth + " visible"));
      rows.add(dlqRow(sqs, consumer, attrs.get(QueueAttributeName.REDRIVE_POLICY)));
      return rows;
    } catch (RuntimeException e) {
      return List.of(new Result("sqs." + consumer, FAILED, e.getClass().getSimpleName()));
    }
  }

  private Result dlqRow(SqsClient sqs, String consumer, String redrivePolicy) {
    String id = "sqs." + consumer + DLQ_SUFFIX;
    if (redrivePolicy == null || redrivePolicy.isBlank()) {
      return new Result(id, UNMEASURED, "no redrive policy on the queue");
    }
    String arn = JSON.readTree(redrivePolicy).path("deadLetterTargetArn").asString();
    String dlqName = arn.substring(arn.lastIndexOf(':') + 1);
    String dlqUrl =
        sqs.getQueueUrl(GetQueueUrlRequest.builder().queueName(dlqName).build()).queueUrl();
    long depth =
        Long.parseLong(
            attributes(sqs, dlqUrl).get(QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES));
    return new Result(id, depth == 0 ? OK : FAILED, depth + " dead-lettered");
  }

  private static Map<QueueAttributeName, String> attributes(SqsClient sqs, String url) {
    return sqs
        .getQueueAttributes(
            GetQueueAttributesRequest.builder()
                .queueUrl(url)
                .attributeNames(
                    QueueAttributeName.APPROXIMATE_NUMBER_OF_MESSAGES,
                    QueueAttributeName.REDRIVE_POLICY)
                .build())
        .attributesAsStrings()
        .entrySet()
        .stream()
        .collect(
            java.util.stream.Collectors.toMap(
                e -> QueueAttributeName.fromValue(e.getKey()), Map.Entry::getValue));
  }
}
