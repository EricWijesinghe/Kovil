package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Expo Push send API. {@code to} is an Expo push token. Ticket errors become DeliveryException. */
@Component
@ConditionalOnProperty(name = "kovil.notify.push.provider", havingValue = "expo")
class ExpoPushGateway implements DeliveryGateway {

  private static final String SEND_PATH = "/--/api/v2/push/send";
  private static final String OK = "ok";

  private final RestClient http;

  ExpoPushGateway(
      RestClient.Builder builder,
      @Value("${kovil.notify.push.base-url:https://exp.host}") String baseUrl) {
    this.http = builder.baseUrl(baseUrl).build();
  }

  record Ticket(String status, String id, String message) {}

  @Override
  public NotifyChannel channel() {
    return NotifyChannel.PUSH;
  }

  @Override
  public String send(Outbound message) {
    Map<String, Object> body =
        Map.of("to", message.to(), "title", message.title(), "body", message.body());
    try {
      Ticket ticket =
          http.post()
              .uri(SEND_PATH)
              .contentType(MediaType.APPLICATION_JSON)
              .body(body)
              .retrieve()
              .body(TicketEnvelope.class)
              .data();
      if (ticket == null || !OK.equals(ticket.status())) {
        throw new DeliveryException("expo: " + (ticket == null ? "no ticket" : ticket.message()));
      }
      return ticket.id();
    } catch (RestClientException e) {
      throw new DeliveryException("expo: " + e.getMessage());
    }
  }

  record TicketEnvelope(Ticket data) {}
}
