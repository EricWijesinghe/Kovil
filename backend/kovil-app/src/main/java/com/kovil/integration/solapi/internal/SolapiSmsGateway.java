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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** SOLAPI SMS/LMS. Used for push-undeliverable fallback and OTP only (ADR-034 rev.1). */
@Component
@ConditionalOnProperty(name = "kovil.notify.sms.provider", havingValue = "solapi")
public class SolapiSmsGateway implements DeliveryGateway {

  static final String SEND_PATH = "/messages/v4/send";
  static final int SMS_MAX_BYTES = 90;

  private final RestClient http;
  private final String apiKey;
  private final String apiSecret;
  private final String from;
  private final Clock clock;

  SolapiSmsGateway(
      RestClient.Builder builder,
      @Value("${kovil.integration.solapi.base-url:https://api.solapi.com}") String baseUrl,
      @Value("${kovil.integration.solapi.api-key}") String apiKey,
      @Value("${kovil.integration.solapi.api-secret}") String apiSecret,
      @Value("${kovil.integration.solapi.from}") String from,
      Clock clock) {
    this.http = builder.baseUrl(baseUrl).build();
    this.apiKey = apiKey;
    this.apiSecret = apiSecret;
    this.from = from;
    this.clock = clock;
  }

  record SendResponse(String messageId, String groupId) {}

  @Override
  public NotifyChannel channel() {
    return NotifyChannel.SMS;
  }

  @Override
  public String send(Outbound message) {
    String date = clock.instant().truncatedTo(ChronoUnit.SECONDS).toString();
    String text = message.title() + "\n" + message.body();
    Map<String, Object> payload =
        Map.of(
            "message", Map.of("to", message.to(), "from", from, "text", text, "type", type(text)));
    try {
      SendResponse response =
          http.post()
              .uri(SEND_PATH)
              .header(
                  HttpHeaders.AUTHORIZATION,
                  SolapiAuth.header(apiKey, apiSecret, date, SolapiAuth.newSalt()))
              .contentType(MediaType.APPLICATION_JSON)
              .body(payload)
              .retrieve()
              .body(SendResponse.class);
      return response == null ? "" : Objects.toString(response.messageId(), "");
    } catch (RestClientException e) {
      throw new DeliveryException("solapi: " + e.getMessage());
    }
  }

  /** SMS when the text fits in 90 bytes, otherwise LMS. Byte count is UTF-8 here (EUC-KR TBD). */
  static String type(String text) {
    return text.getBytes(StandardCharsets.UTF_8).length <= SMS_MAX_BYTES ? "SMS" : "LMS";
  }
}
