package com.kovil.integration.solapi.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * SOLAPI 알림톡 (Kakao AlimTalk). Pre-approved template code + variables. SMS fallback is done by the
 * notify chain, not by SOLAPI ({@code disableSms}), so every fallback is recorded once.
 */
@Component
@ConditionalOnProperty(name = "kovil.notify.alimtalk.provider", havingValue = "solapi")
public class SolapiAlimtalkGateway implements DeliveryGateway {

  static final String ALIMTALK_TYPE = "ATA";

  private final RestClient http;
  private final String apiKey;
  private final String apiSecret;
  private final String from;
  private final String pfId;
  private final Clock clock;

  SolapiAlimtalkGateway(
      RestClient.Builder builder,
      @Value("${kovil.integration.solapi.base-url:https://api.solapi.com}") String baseUrl,
      @Value("${kovil.integration.solapi.api-key:}") String apiKey,
      @Value("${kovil.integration.solapi.api-secret:}") String apiSecret,
      @Value("${kovil.integration.solapi.from:}") String from,
      @Value("${kovil.integration.solapi.alimtalk.pf-id:}") String pfId,
      Clock clock) {
    if (apiKey.isBlank() || apiSecret.isBlank() || from.isBlank() || pfId.isBlank()) {
      throw new IllegalStateException(
          "solapi alimtalk: api-key, api-secret, from and pf-id required");
    }
    this.http = builder.baseUrl(baseUrl).build();
    this.apiKey = apiKey;
    this.apiSecret = apiSecret;
    this.from = from;
    this.pfId = pfId;
    this.clock = clock;
  }

  @Override
  public NotifyChannel channel() {
    return NotifyChannel.ALIMTALK;
  }

  @Override
  public String send(Outbound message) {
    if (message.templateCode() == null || message.templateCode().isBlank()) {
      throw new DeliveryException("solapi: alimtalk template code missing");
    }
    String date = clock.instant().truncatedTo(ChronoUnit.SECONDS).toString();
    try {
      SolapiSmsGateway.SendResponse response =
          http.post()
              .uri(SolapiSmsGateway.SEND_PATH)
              .header(
                  HttpHeaders.AUTHORIZATION,
                  SolapiAuth.header(apiKey, apiSecret, date, SolapiAuth.newSalt()))
              .contentType(MediaType.APPLICATION_JSON)
              .body(payload(message))
              .retrieve()
              .body(SolapiSmsGateway.SendResponse.class);
      return response == null ? "" : String.valueOf(response.messageId());
    } catch (RestClientException e) {
      throw new DeliveryException("solapi: " + e.getMessage());
    }
  }

  Map<String, Object> payload(Outbound message) {
    Map<String, Object> kakao =
        Map.of(
            "pfId",
            pfId,
            "templateId",
            message.templateCode(),
            "variables",
            kakaoVariables(message.variables()),
            "disableSms",
            true);
    return Map.of(
        "message",
        Map.of(
            "to", message.to(),
            "from", from,
            "text", message.body(),
            "type", ALIMTALK_TYPE,
            "kakaoOptions", kakao));
  }

  /** Our {name} placeholders become SOLAPI's #{name} variable keys. */
  static Map<String, String> kakaoVariables(Map<String, String> variables) {
    return variables.entrySet().stream()
        .collect(Collectors.toMap(e -> "#{" + e.getKey() + "}", Map.Entry::getValue));
  }
}
