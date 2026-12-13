package com.kovil.integration.carrier.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.integration.carrier.api.CarrierStatus;
import com.kovil.integration.carrier.api.CarrierUnavailableException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class DeliveryTrackerGatewayTest {

  private static final Instant NOW = Instant.parse("2027-03-02T01:00:00Z");
  private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
  private final JsonMapper json = JsonMapper.shared();

  private DeliveryTrackerGateway gateway(String id, String secret, int perMinute) {
    var properties = new DeliveryTrackerProperties(null, id, secret, perMinute);
    var keys = new DeliveryTrackerKeys(properties, new FakeIntegrationCredentials());
    return new DeliveryTrackerGateway(properties, keys, json, clock);
  }

  @Test
  void unconfiguredKeysFailClosedWithoutCallingVendor() {
    var gateway = gateway("", "", 60);

    assertThatThrownBy(() -> gateway.track(CarrierCode.HANJIN, "1234"))
        .isInstanceOf(CarrierUnavailableException.class);
  }

  @Test
  void parsesDeliveredLastEvent() {
    var root =
        json.readTree(
            """
            {"data":{"track":{"lastEvent":{"time":"2027-03-01T10:15:00+09:00",\
            "status":{"code":"DELIVERED"}}}}}""");

    var snapshot = gateway("id", "secret", 60).toSnapshot(root);

    assertThat(snapshot.status()).isEqualTo(CarrierStatus.DELIVERED);
    assertThat(snapshot.lastEventAt()).isEqualTo(Instant.parse("2027-03-01T01:15:00Z"));
  }

  @Test
  void graphqlErrorsAndMissingTrackFailForRetry() {
    var gateway = gateway("id", "secret", 60);

    assertThatThrownBy(
            () -> gateway.toSnapshot(json.readTree("{\"errors\":[{\"message\":\"x\"}]}")))
        .isInstanceOf(CarrierUnavailableException.class);
    assertThatThrownBy(() -> gateway.toSnapshot(json.readTree("{\"data\":{\"track\":null}}")))
        .isInstanceOf(CarrierUnavailableException.class);
  }

  @Test
  void rateLimitRejectsCallsOverBudget() {
    var limiter = new CarrierCallLimiter(2, clock);

    assertThat(limiter.tryAcquire()).isTrue();
    assertThat(limiter.tryAcquire()).isTrue();
    assertThat(limiter.tryAcquire()).isFalse();
  }
}
