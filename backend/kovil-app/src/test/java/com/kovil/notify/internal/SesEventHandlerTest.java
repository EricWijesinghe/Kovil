package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.kovil.shared.error.ProblemException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class SesEventHandlerTest {

  private static final String TOKEN = "s3cret-token";
  private final EmailSuppressionRepository suppressions = mock(EmailSuppressionRepository.class);
  private final SesEventHandler handler =
      new SesEventHandler(new ObjectMapper(), suppressions, TOKEN);

  @Test
  void permanentBounceSuppressesEveryRecipient() {
    String event =
        "{\"eventType\":\"Bounce\",\"bounce\":{\"bounceType\":\"Permanent\","
            + "\"bouncedRecipients\":[{\"emailAddress\":\"a@x.test\"},{\"emailAddress\":\"b@x.test\"}]}}";

    handler.handle(TOKEN, SesEventHandler.NOTIFICATION, envelope(event));

    verify(suppressions).suppress("a@x.test", "PERMANENT_BOUNCE");
    verify(suppressions).suppress("b@x.test", "PERMANENT_BOUNCE");
  }

  @Test
  void transientBounceAndDeliveryAreIgnored() {
    String transient_ =
        "{\"eventType\":\"Bounce\",\"bounce\":{\"bounceType\":\"Transient\","
            + "\"bouncedRecipients\":[{\"emailAddress\":\"a@x.test\"}]}}";
    String delivery = "{\"eventType\":\"Delivery\",\"delivery\":{}}";

    handler.handle(TOKEN, SesEventHandler.NOTIFICATION, envelope(transient_));
    handler.handle(TOKEN, SesEventHandler.NOTIFICATION, envelope(delivery));

    verify(suppressions, never())
        .suppress(
            org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
  }

  @Test
  void complaintSuppressesWithComplaintReason() {
    String event =
        "{\"eventType\":\"Complaint\",\"complaint\":{\"complainedRecipients\":"
            + "[{\"emailAddress\":\"c@x.test\"}]}}";

    handler.handle(TOKEN, SesEventHandler.NOTIFICATION, envelope(event));

    verify(suppressions).suppress("c@x.test", "COMPLAINT");
  }

  @Test
  void wrongOrMissingTokenIsForbiddenAndNothingIsRecorded() {
    String event =
        "{\"eventType\":\"Complaint\",\"complaint\":{\"complainedRecipients\":[{\"emailAddress\":\"c@x.test\"}]}}";

    assertThatThrownBy(() -> handler.handle("wrong", SesEventHandler.NOTIFICATION, envelope(event)))
        .isInstanceOf(ProblemException.class);
    assertThatThrownBy(() -> handler.handle(null, SesEventHandler.NOTIFICATION, envelope(event)))
        .isInstanceOf(ProblemException.class);
    verify(suppressions, never())
        .suppress(
            org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
  }

  @Test
  void subscribeUrlOutsideSnsIsRejectedWithoutFetching() {
    String confirm = "{\"SubscribeURL\":\"https://evil.example.com/confirm\"}";

    assertThatThrownBy(() -> handler.handle(TOKEN, SesEventHandler.CONFIRMATION, confirm))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void nonJsonBodyIsBadRequest() {
    assertThatThrownBy(() -> handler.handle(TOKEN, SesEventHandler.NOTIFICATION, "not json"))
        .isInstanceOf(ProblemException.class);
  }

  private static String envelope(String message) {
    return "{\"Type\":\"Notification\",\"Message\":" + quote(message) + "}";
  }

  private static String quote(String message) {
    return "\"" + message.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }
}
