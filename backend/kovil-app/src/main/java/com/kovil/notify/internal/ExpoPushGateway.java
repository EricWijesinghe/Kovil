package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.api.DeliveryGateway;
import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import com.kovil.system.api.IntegrationCredentials;
import com.kovil.system.api.IntegrationProbe;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Expo Push send and receipts API. {@code to} is one Expo push token. Ticket and receipt errors
 * become DeliveryException; receipts drive token pruning in {@link PushReceiptChecker}. When the
 * developer console holds an Expo access token (enhanced push security) it is sent as a bearer
 * token, read per call. Also the {@code push} Test-connection probe.
 */
@Component
@ConditionalOnProperty(name = "kovil.notify.push.provider", havingValue = "expo")
class ExpoPushGateway implements DeliveryGateway, IntegrationProbe {

  static final String VENDOR = "push";
  static final String ACCESS_TOKEN = "integrations.push.access_token";

  private static final String SEND_PATH = "/--/api/v2/push/send";
  private static final String RECEIPTS_PATH = "/--/api/v2/push/getReceipts";
  private static final String OK = "ok";

  private final RestClient http;
  private final IntegrationCredentials credentials;
  private final String envAccessToken;

  @Autowired
  ExpoPushGateway(
      RestClient.Builder builder,
      @Value("${kovil.notify.push.base-url:https://exp.host}") String baseUrl,
      IntegrationCredentials credentials,
      @Value("${kovil.notify.push.access-token:}") String envAccessToken) {
    this.http = builder.baseUrl(baseUrl).build();
    this.credentials = credentials;
    this.envAccessToken =
        envAccessToken == null || envAccessToken.isBlank() ? null : envAccessToken;
  }

  ExpoPushGateway(RestClient.Builder builder, String baseUrl, IntegrationCredentials credentials) {
    this(builder, baseUrl, credentials, null);
  }

  /** Console token first, env second; none means plain Expo push (no enhanced security). */
  private void authorize(HttpHeaders headers) {
    credentials
        .secret(ACCESS_TOKEN)
        .or(() -> java.util.Optional.ofNullable(envAccessToken))
        .ifPresent(headers::setBearerAuth);
  }

  @Override
  public String vendor() {
    return VENDOR;
  }

  @Override
  public boolean configured() {
    return credentials.enabled(VENDOR);
  }

  /** An empty receipts query: 200 proves reachability and, with a token, that Expo accepts it. */
  @Override
  public ProbeResult probe() {
    if (!configured()) {
      return ProbeResult.notConfigured();
    }
    try {
      http.post()
          .uri(RECEIPTS_PATH)
          .headers(this::authorize)
          .contentType(MediaType.APPLICATION_JSON)
          .body(Map.of("ids", List.of()))
          .retrieve()
          .toBodilessEntity();
      return ProbeResult.passed();
    } catch (RestClientResponseException e) {
      int status = e.getStatusCode().value();
      return status == 401 || status == 403 ? ProbeResult.rejected() : ProbeResult.unreachable();
    } catch (RestClientException e) {
      return ProbeResult.unreachable();
    }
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
    Map<String, Object> body =
        Map.of("to", message.to(), "title", message.title(), "body", message.body());
    try {
      Ticket ticket =
          http.post()
              .uri(SEND_PATH)
              .headers(this::authorize)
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
              .headers(this::authorize)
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
