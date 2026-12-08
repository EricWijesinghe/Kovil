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
public class SolapiAlimtalkGateway implements DeliveryGateway {

  static final String ALIMTALK_TYPE = "ATA";

  private final RestClient.Builder builder;
  private final String baseUrl;
  private final String provider;
  private final SolapiSettings settings;
  private final Clock clock;

  SolapiAlimtalkGateway(
      RestClient.Builder builder,
      @Value("${kovil.integration.solapi.base-url:https://api.solapi.com}") String baseUrl,
      @Value("${kovil.notify.alimtalk.provider:none}") String provider,
      SolapiSettings settings,
      Clock clock) {
    this.builder = builder;
    this.baseUrl = baseUrl;
    this.provider = provider;
    this.settings = settings;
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
    SolapiSettings.Keys keys = settings.keys().orElse(null);
    String pfId = settings.pfId().orElse(null);
    if (keys == null || pfId == null) {
      return SolapiSmsGateway.DormantChannel.send(provider, NotifyChannel.ALIMTALK);
    }
    String date = clock.instant().truncatedTo(ChronoUnit.SECONDS).toString();
    try {
      SolapiSmsGateway.SendResponse response =
          builder
              .baseUrl(baseUrl)
              .build()
              .post()
              .uri(SolapiSmsGateway.SEND_PATH)
              .header(
                  HttpHeaders.AUTHORIZATION,
                  SolapiAuth.header(keys.apiKey(), keys.apiSecret(), date, SolapiAuth.newSalt()))
              .contentType(MediaType.APPLICATION_JSON)
              .body(payload(message, keys.sender(), pfId))
              .retrieve()
              .body(SolapiSmsGateway.SendResponse.class);
      return response == null ? "" : String.valueOf(response.messageId());
    } catch (RestClientException e) {
      throw new DeliveryException("solapi: " + e.getMessage());
    }
  }

  Map<String, Object> payload(Outbound message, String from, String pfId) {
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
