package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Expo Push send and receipts API. {@code to} is one Expo push token. Ticket and receipt errors
 * become DeliveryException; receipts drive token pruning in {@link PushReceiptChecker}.
 */
@Component
@ConditionalOnProperty(name = "kovil.notify.push.provider", havingValue = "expo")
class ExpoPushGateway implements DeliveryGateway {

  private static final String SEND_PATH = "/--/api/v2/push/send";
  private static final String RECEIPTS_PATH = "/--/api/v2/push/getReceipts";
  private static final String OK = "ok";

  private final RestClient http;

  ExpoPushGateway(
      RestClient.Builder builder,
      @Value("${kovil.notify.push.base-url:https://exp.host}") String baseUrl) {
    this.http = builder.baseUrl(baseUrl).build();
  }

  record Ticket(String status, String id, String message) {}

  /** Receipt for one ticket. {@code status} is "ok" or "error"; details.error carries the code. */
  record Receipt(String status, String message, Map<String, String> details) {

    boolean deviceNotRegistered() {
      return "error".equals(status)
          && details != null
          && "DeviceNotRegistered".equals(details.get("error"));
    }
  }

  @Override
  public NotifyChannel channel() {
    return NotifyChannel.PUSH;
  }

  @Override
  public String send(Outbound message) {
    Map<String, Object> body = new java.util.LinkedHashMap<>();
    body.put("to", message.to());
    body.put("title", message.title());
    body.put("body", message.body());
    // For PUSH, Outbound.variables is the app payload (e.g. the screen a tap opens).
    if (message.variables() != null && !message.variables().isEmpty()) {
      body.put("data", message.variables());
    }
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

  /** Receipts keyed by ticket id. Missing keys mean Expo has not produced a receipt yet. */
  Map<String, Receipt> receipts(Collection<String> ticketIds) {
    try {
      ReceiptsEnvelope envelope =
          http.post()
              .uri(RECEIPTS_PATH)
              .contentType(MediaType.APPLICATION_JSON)
              .body(Map.of("ids", List.copyOf(ticketIds)))
              .retrieve()
              .body(ReceiptsEnvelope.class);
      return envelope == null || envelope.data() == null ? Map.of() : envelope.data();
    } catch (RestClientException e) {
      throw new DeliveryException("expo receipts: " + e.getMessage());
    }
  }

  record TicketEnvelope(Ticket data) {}

  record ReceiptsEnvelope(Map<String, Receipt> data) {}
}
