package com.kovil.integration.carrier.internal;

import com.kovil.system.api.IntegrationProbe;
import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Test connection for delivery tracking. Registered whatever {@code
 * kovil.carrier.tracking.provider} is, so the developer can verify keys before switching the poller
 * to Delivery Tracker.
 */
@Component
class DeliveryTrackerProbe implements IntegrationProbe {

  private static final String QUERY = "query { carriers(first: 1) { edges { node { id } } } }";
  private static final Set<String> AUTH_CODES = Set.of("UNAUTHENTICATED", "FORBIDDEN");
  private static final int UNAUTHORIZED = 401;
  private static final int FORBIDDEN = 403;

  private final RestClient http;
  private final DeliveryTrackerKeys keys;
  private final ObjectMapper json;

  DeliveryTrackerProbe(
      RestClient.Builder builder,
      DeliveryTrackerKeys keys,
      DeliveryTrackerProperties properties,
      ObjectMapper json) {
    this.http = builder.baseUrl(properties.baseUrl()).build();
    this.keys = keys;
    this.json = json;
  }

  @Override
  public String vendor() {
    return DeliveryTrackerKeys.VENDOR;
  }

  @Override
  public boolean configured() {
    return keys.configured();
  }

  @Override
  public ProbeResult probe() {
    if (!keys.configured()) {
      return ProbeResult.notConfigured();
    }
    try {
      String raw =
          http.post()
              .header(HttpHeaders.AUTHORIZATION, keys.authHeader())
              .contentType(MediaType.APPLICATION_JSON)
              .body(json.createObjectNode().put("query", QUERY).toString())
              .retrieve()
              .body(String.class);
      return classify(json.readTree(raw == null ? "{}" : raw));
    } catch (RestClientResponseException e) {
      int status = e.getStatusCode().value();
      return status == UNAUTHORIZED || status == FORBIDDEN
          ? ProbeResult.rejected()
          : ProbeResult.unreachable();
    } catch (RestClientException | JacksonException e) {
      return ProbeResult.unreachable();
    }
  }

  private static ProbeResult classify(JsonNode root) {
    JsonNode errors = root.path("errors");
    if (!errors.isArray() || errors.isEmpty()) {
      return root.has("data") ? ProbeResult.passed() : ProbeResult.unreachable();
    }
    for (JsonNode error : errors) {
      if (AUTH_CODES.contains(error.path("extensions").path("code").asString())) {
        return ProbeResult.rejected();
      }
    }
    return ProbeResult.unreachable();
  }
}
