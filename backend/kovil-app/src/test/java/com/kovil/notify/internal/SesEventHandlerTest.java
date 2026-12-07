package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.kovil.shared.error.ProblemException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class SesEventHandlerTest {

  private static final String TOKEN = "s3cret-token";
  private static final String BOUNCE =
      "{\"eventType\":\"Bounce\",\"bounce\":{\"bounceType\":\"Permanent\","
          + "\"bouncedRecipients\":[{\"emailAddress\":\"a@x.test\"},{\"emailAddress\":\"b@x.test\"}]}}";
  private static final String COMPLAINT =
      "{\"eventType\":\"Complaint\",\"complaint\":{\"complainedRecipients\":"
          + "[{\"emailAddress\":\"c@x.test\"}]}}";

  private final ObjectMapper json = new ObjectMapper();
  private final EmailSuppressionRepository suppressions = mock(EmailSuppressionRepository.class);
  private final AtomicInteger certFetches = new AtomicInteger();
  private final SnsSignatureVerifier verifier =
      new SnsSignatureVerifier(
          SnsFixture.TOPIC,
          Clock.systemUTC(),
          uri -> {
            certFetches.incrementAndGet();
            return SnsFixture.certificate();
          });
  private final SesEventHandler handler = new SesEventHandler(json, suppressions, verifier, TOKEN);

  @Test
  void permanentBounceSuppressesEveryRecipient() {
    handler.handle(TOKEN, notification(BOUNCE, Instant.now(), "2"));

    verify(suppressions).suppress("a@x.test", "PERMANENT_BOUNCE");
    verify(suppressions).suppress("b@x.test", "PERMANENT_BOUNCE");
  }

  @Test
  void signatureVersionOneIsAccepted() {
    handler.handle(TOKEN, notification(COMPLAINT, Instant.now(), "1"));

    verify(suppressions).suppress("c@x.test", "COMPLAINT");
  }

  @Test
  void transientBounceAndDeliveryAreIgnored() {
    String transient_ =
        "{\"eventType\":\"Bounce\",\"bounce\":{\"bounceType\":\"Transient\","
            + "\"bouncedRecipients\":[{\"emailAddress\":\"a@x.test\"}]}}";
    String delivery = "{\"eventType\":\"Delivery\",\"delivery\":{}}";

    handler.handle(TOKEN, notification(transient_, Instant.now(), "2"));
    handler.handle(TOKEN, notification(delivery, Instant.now(), "2"));

    verify(suppressions, never()).suppress(anyString(), anyString());
  }

  @Test
  void wrongOrMissingTokenIsForbiddenAndNothingIsRecorded() {
    String body = notification(COMPLAINT, Instant.now(), "2");

    assertThatThrownBy(() -> handler.handle("wrong", body)).isInstanceOf(ProblemException.class);
    assertThatThrownBy(() -> handler.handle(null, body)).isInstanceOf(ProblemException.class);
    verify(suppressions, never()).suppress(anyString(), anyString());
  }

  @Test
  void tamperedMessageFailsSignatureAndNothingIsRecorded() {
    Map<String, String> body = signedNotification(COMPLAINT, Instant.now(), "2");
    body.put("Message", COMPLAINT.replace("c@x.test", "victim@x.test"));

    assertThatThrownBy(() -> handler.handle(TOKEN, SnsFixture.toJson(json, body)))
        .isInstanceOf(ProblemException.class);
    verify(suppressions, never()).suppress(anyString(), anyString());
  }

  @Test
  void staleMessageIsForbidden() {
    Instant twoHoursAgo = Instant.now().minus(Duration.ofHours(2));
    String body = notification(COMPLAINT, twoHoursAgo, "2");

    assertThatThrownBy(() -> handler.handle(TOKEN, body)).isInstanceOf(ProblemException.class);
    verify(suppressions, never()).suppress(anyString(), anyString());
  }

  @Test
  void replayedMessageIdIsForbiddenTheSecondTime() {
    String body = notification(COMPLAINT, Instant.now(), "2");
    handler.handle(TOKEN, body);

    assertThatThrownBy(() -> handler.handle(TOKEN, body)).isInstanceOf(ProblemException.class);
    verify(suppressions).suppress("c@x.test", "COMPLAINT");
  }

  @Test
  void messageForAnotherTopicIsForbidden() {
    Map<String, String> fields =
        Map.of("Message", COMPLAINT, "MessageId", UUID.randomUUID().toString());
    String body =
        SnsFixture.toJson(
            json,
            SnsFixture.signed(
                SesEventHandler.NOTIFICATION,
                "arn:aws:sns:ap-northeast-2:999999999999:other",
                Instant.now(),
                "2",
                fields));

    assertThatThrownBy(() -> handler.handle(TOKEN, body)).isInstanceOf(ProblemException.class);
    verify(suppressions, never()).suppress(anyString(), anyString());
  }

  @Test
  void confirmationForAnotherTopicIsForbiddenWithoutFetching() {
    Map<String, String> fields =
        Map.of(
            "Message", "confirm",
            "MessageId", UUID.randomUUID().toString(),
            "SubscribeURL", "https://sns.ap-northeast-2.amazonaws.com/?Action=ConfirmSubscription",
            "Token", "tok");
    String body =
        SnsFixture.toJson(
            json,
            SnsFixture.signed(
                SesEventHandler.CONFIRMATION,
                "arn:aws:sns:ap-northeast-2:999999999999:other",
                Instant.now(),
                "2",
                fields));

    assertThatThrownBy(() -> handler.handle(TOKEN, body)).isInstanceOf(ProblemException.class);
    assertThatCertNotFetched();
  }

  @Test
  void signingCertOutsideSnsIsRejectedWithoutFetching() {
    Map<String, String> body = signedNotification(COMPLAINT, Instant.now(), "2");
    body.put("SigningCertURL", "https://evil.example.com/SimpleNotificationService-x.pem");

    assertThatThrownBy(() -> handler.handle(TOKEN, SnsFixture.toJson(json, body)))
        .isInstanceOf(ProblemException.class);
    assertThatCertNotFetched();
  }

  @Test
  void signingCertIsFetchedOncePerUrl() {
    handler.handle(TOKEN, notification(COMPLAINT, Instant.now(), "2"));
    handler.handle(TOKEN, notification(COMPLAINT, Instant.now(), "2"));

    assertThat(certFetches.get()).isEqualTo(1);
  }

  @Test
  void nonJsonBodyIsBadRequest() {
    assertThatThrownBy(() -> handler.handle(TOKEN, "not json"))
        .isInstanceOf(ProblemException.class);
  }

  private void assertThatCertNotFetched() {
    assertThat(certFetches.get()).isZero();
  }

  private Map<String, String> signedNotification(String event, Instant ts, String version) {
    Map<String, String> fields = new HashMap<>();
    fields.put("Message", event);
    fields.put("MessageId", UUID.randomUUID().toString());
    return SnsFixture.signed(SesEventHandler.NOTIFICATION, SnsFixture.TOPIC, ts, version, fields);
  }

  private String notification(String event, Instant ts, String version) {
    return SnsFixture.toJson(json, signedNotification(event, ts, version));
  }
}
