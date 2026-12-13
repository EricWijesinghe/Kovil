package com.kovil.integration.carrier.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierStatus;
import com.kovil.integration.carrier.api.CarrierTrackingPort;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import com.kovil.integration.carrier.api.TrackingSnapshot;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Delivery Tracker GraphQL adapter, polled by TrackingPoller. Field names and endpoint are
 * UNVERIFIED (docs page rendered without the schema). Refuses every call unless both keys are set.
 */
@Component
@ConditionalOnProperty(name = "kovil.carrier.tracking.provider", havingValue = "delivery-tracker")
class DeliveryTrackerGateway implements CarrierTrackingPort {

  private static final String QUERY =
      "query Track($carrierId: ID!, $trackingNumber: String!) {"
          + " track(carrierId: $carrierId, trackingNumber: $trackingNumber) {"
          + " lastEvent { time status { code } } } }";

  private static final String NOT_FOUND = "NOT_FOUND";

  private final DeliveryTrackerProperties properties;
  private final ObjectMapper json;
  private final Clock clock;
  private final CarrierCallLimiter limiter;
  private final CarrierCallLimiter entryLimiter;
  private final RestClient client;

  DeliveryTrackerGateway(DeliveryTrackerProperties properties, ObjectMapper json, Clock clock) {
    this.properties = properties;
    this.json = json;
    this.clock = clock;
    // Entry checks (sellers saving waybills) get their own half of the vendor budget, so a burst of
    // saves cannot starve TrackingPoller and stalled polling cannot block saves.
    int entryBudget = Math.max(1, properties.maxCallsPerMinute() / 2);
    this.entryLimiter = new CarrierCallLimiter(entryBudget, clock);
    this.limiter =
        new CarrierCallLimiter(Math.max(1, properties.maxCallsPerMinute() - entryBudget), clock);
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(3_000);
    factory.setReadTimeout(10_000);
    this.client =
        RestClient.builder().baseUrl(properties.baseUrl()).requestFactory(factory).build();
  }

  @Override
  public TrackingSnapshot track(CarrierCode carrier, String trackingNo) {
    if (!properties.configured()) {
      throw new CarrierUnavailableException("carrier tracking not configured", null);
    }
    if (!limiter.tryAcquire()) {
      throw new CarrierUnavailableException("carrier tracking rate limit reached", null);
    }
    return toSnapshot(post(carrier, trackingNo));
  }

  @Override
  public boolean exists(CarrierCode carrier, String trackingNo) {
    if (!properties.configured()) {
      throw new CarrierUnavailableException("carrier tracking not configured", null);
    }
    if (!entryLimiter.tryAcquire()) {
      throw new CarrierUnavailableException("carrier tracking rate limit reached", null);
    }
    return existsIn(post(carrier, trackingNo));
  }

  /**
   * A NOT_FOUND error or a null track means the carrier has no such waybill; a track without events
   * is registered but not scanned yet. UNVERIFIED against the vendor schema, like the rest of this
   * adapter.
   */
  boolean existsIn(JsonNode root) {
    JsonNode errors = root.path("errors");
    if (errors.isArray() && !errors.isEmpty()) {
      for (JsonNode error : errors) {
        if (NOT_FOUND.equals(error.path("extensions").path("code").asString())) {
          return false;
        }
      }
      throw new CarrierUnavailableException("delivery tracker returned errors", null);
    }
    JsonNode track = root.path("data").path("track");
    if (track.isMissingNode()) {
      throw new CarrierUnavailableException("delivery tracker reply without track", null);
    }
    return !track.isNull();
  }

  private JsonNode post(CarrierCode carrier, String trackingNo) {
    var body = json.createObjectNode();
    body.put("query", QUERY);
    var variables = body.putObject("variables");
    variables.put("carrierId", DeliveryTrackerCarrierIds.of(carrier));
    variables.put("trackingNumber", trackingNo);
    try {
      String raw =
          client
              .post()
              .header(HttpHeaders.AUTHORIZATION, authHeader())
              .contentType(MediaType.APPLICATION_JSON)
              .body(body.toString())
              .retrieve()
              .body(String.class);
      return json.readTree(raw == null ? "{}" : raw);
    } catch (RestClientException | JacksonException ex) {
      throw new CarrierUnavailableException("delivery tracker call failed", ex);
    }
  }

  private String authHeader() {
    return "TRACKQL-API-KEY " + properties.clientId() + ":" + properties.clientSecret();
  }

  TrackingSnapshot toSnapshot(JsonNode root) {
    if (root.path("errors").isArray() && !root.path("errors").isEmpty()) {
      throw new CarrierUnavailableException("delivery tracker returned errors", null);
    }
    JsonNode last = root.path("data").path("track").path("lastEvent");
    if (last.isMissingNode() || last.isNull()) {
      throw new CarrierUnavailableException("no carrier scan yet or waybill unknown", null);
    }
    CarrierStatus status =
        DeliveryTrackerStatusMapper.normalize(last.path("status").path("code").asString());
    return new TrackingSnapshot(status, eventTime(last.path("time").asString()));
  }

  private Instant eventTime(String raw) {
    try {
      return raw.isBlank() ? clock.instant() : OffsetDateTime.parse(raw).toInstant();
    } catch (DateTimeParseException ex) {
      throw new CarrierUnavailableException("unparseable carrier event time", ex);
    }
  }
}
