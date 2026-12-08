package com.kovil.integration.solapi.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * SOLAPI SMS/LMS. Used for push-undeliverable fallback and OTP only (ADR-034 rev.1). Dormant until
 * credentials exist; the local profile then logs and reports a fake id, other profiles fail closed.
 */
@Component
public class SolapiSmsGateway implements DeliveryGateway {

  static final String SEND_PATH = "/messages/v4/send";
  static final int SMS_MAX_BYTES = 90;

  private static final Logger LOG = LoggerFactory.getLogger(SolapiSmsGateway.class);

  private final RestClient.Builder builder;
  private final String baseUrl;
  private final String provider;
  private final SolapiSettings settings;
  private final Clock clock;

  SolapiSmsGateway(
      RestClient.Builder builder,
      @Value("${kovil.integration.solapi.base-url:https://api.solapi.com}") String baseUrl,
      @Value("${kovil.notify.sms.provider:local}") String provider,
      SolapiSettings settings,
      Clock clock) {
    this.builder = builder;
    this.baseUrl = baseUrl;
    this.provider = provider;
    this.settings = settings;
    this.clock = clock;
  }

  record SendResponse(String messageId, String groupId) {}

  @Override
  public NotifyChannel channel() {
    return NotifyChannel.SMS;
  }

  @Override
  public String send(Outbound message) {
    SolapiSettings.Keys keys = settings.keys().orElse(null);
    if (keys == null) {
      return DormantChannel.send(provider, NotifyChannel.SMS);
    }
    String date = clock.instant().truncatedTo(ChronoUnit.SECONDS).toString();
    String text = message.title() + "\n" + message.body();
    Map<String, Object> payload =
        Map.of(
            "message",
            Map.of("to", message.to(), "from", keys.sender(), "text", text, "type", type(text)));
    try {
      SendResponse response =
          client()
              .post()
              .uri(SEND_PATH)
              .header(
                  HttpHeaders.AUTHORIZATION,
                  SolapiAuth.header(keys.apiKey(), keys.apiSecret(), date, SolapiAuth.newSalt()))
              .contentType(MediaType.APPLICATION_JSON)
              .body(payload)
              .retrieve()
              .body(SendResponse.class);
      return response == null ? "" : Objects.toString(response.messageId(), "");
    } catch (RestClientException e) {
      throw new DeliveryException("solapi: " + e.getMessage());
    }
  }

  RestClient client() {
    return builder.baseUrl(baseUrl).build();
  }

  /** SMS when the text fits in 90 bytes, otherwise LMS. Byte count is UTF-8 here (EUC-KR TBD). */
  static String type(String text) {
    return text.getBytes(StandardCharsets.UTF_8).length <= SMS_MAX_BYTES ? "SMS" : "LMS";
  }

  /** Shared by both SOLAPI channels when credentials are missing. */
  static final class DormantChannel {

    private DormantChannel() {}

    static String send(String provider, NotifyChannel channel) {
      if (!"local".equals(provider)) {
        throw new DeliveryException("provider not configured");
      }
      // Logs the channel only, never the recipient or the body (same rule as LoggingGateway).
      LOG.info("notify.sent channel={}", channel);
      return "local-" + UUID.randomUUID();
    }
  }
}
