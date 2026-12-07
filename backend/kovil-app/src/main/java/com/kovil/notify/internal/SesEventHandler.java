package com.kovil.notify.internal;

import com.kovil.shared.error.ProblemException;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * SES configuration-set events via SNS. Permanent bounces and complaints go to the suppression
 * list; transient bounces and deliveries are ignored. Fails closed when no shared token is set.
 * shortcut: SNS signature is not verified; the URL token gates the endpoint. Upgrade to X.509
 * signature checks before the topic is exposed outside the AWS account.
 */
@Service
public class SesEventHandler {

  static final String CONFIRMATION = "SubscriptionConfirmation";
  static final String NOTIFICATION = "Notification";
  private static final Pattern SNS_HOST = Pattern.compile("^sns\\.[a-z0-9-]+\\.amazonaws\\.com$");
  private static final Logger LOG = LoggerFactory.getLogger(SesEventHandler.class);

  private final ObjectMapper json;
  private final EmailSuppressionRepository suppressions;
  private final String sharedToken;
  private final HttpClient http =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

  SesEventHandler(
      ObjectMapper json,
      EmailSuppressionRepository suppressions,
      @Value("${kovil.notify.email.sns-token:}") String sharedToken) {
    this.json = json;
    this.suppressions = suppressions;
    this.sharedToken = sharedToken;
  }

  public void handle(String token, String messageType, String body) {
    if (sharedToken.isBlank() || token == null || !tokenMatches(token)) {
      throw ProblemException.forbidden("ses event token rejected");
    }
    JsonNode envelope = parse(body);
    if (CONFIRMATION.equals(messageType)) {
      confirm(envelope.path("SubscribeURL").asString());
    } else if (NOTIFICATION.equals(messageType)) {
      recordEvent(parse(envelope.path("Message").asString()));
    }
  }

  private boolean tokenMatches(String token) {
    return MessageDigest.isEqual(
        sharedToken.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8));
  }

  private JsonNode parse(String body) {
    try {
      return json.readTree(body);
    } catch (JacksonException e) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, "INVALID_BODY", "sns body is not json");
    }
  }

  /** Confirms the subscription; only SNS hosts are fetched (no SSRF through this endpoint). */
  private void confirm(String subscribeUrl) {
    URI uri = snsUri(subscribeUrl);
    try {
      HttpResponse<Void> res =
          http.send(
              HttpRequest.newBuilder(uri).GET().build(), HttpResponse.BodyHandlers.discarding());
      LOG.info("sns subscription confirm status={}", res.statusCode());
    } catch (IOException e) {
      throw new ProblemException(HttpStatus.BAD_GATEWAY, "SNS_CONFIRM_FAILED", "confirm failed");
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ProblemException(HttpStatus.BAD_GATEWAY, "SNS_CONFIRM_FAILED", "interrupted");
    }
  }

  private static URI snsUri(String url) {
    try {
      URI uri = new URI(url);
      boolean snsHost = uri.getHost() != null && SNS_HOST.matcher(uri.getHost()).matches();
      if ("https".equals(uri.getScheme()) && snsHost) {
        return uri;
      }
    } catch (URISyntaxException e) {
      LOG.debug("unparseable SubscribeURL", e);
    }
    throw new ProblemException(HttpStatus.BAD_REQUEST, "INVALID_BODY", "bad SubscribeURL");
  }

  private void recordEvent(JsonNode event) {
    String type = event.path("eventType").asString(event.path("notificationType").asString());
    if ("Bounce".equals(type) && "Permanent".equals(event.at("/bounce/bounceType").asString())) {
      suppressAll(event.at("/bounce/bouncedRecipients"), "PERMANENT_BOUNCE");
    } else if ("Complaint".equals(type)) {
      suppressAll(event.at("/complaint/complainedRecipients"), "COMPLAINT");
    }
  }

  private void suppressAll(JsonNode recipients, String reason) {
    for (JsonNode recipient : recipients) {
      String address = recipient.path("emailAddress").asString("");
      if (!address.isBlank()) {
        suppressions.suppress(address, reason);
      }
    }
  }
}
