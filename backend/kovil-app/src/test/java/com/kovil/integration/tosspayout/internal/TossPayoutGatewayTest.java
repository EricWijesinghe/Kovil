package com.kovil.integration.tosspayout.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.settlement.api.PayoutGateway.Command;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class TossPayoutGatewayTest {

  private static final String KEY =
      "00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff";

  @Test
  void refusesEveryCallWhenKeysAreMissing() {
    TossPayoutGateway gateway = gateway(new TossPayoutProperties(null, "", ""));

    assertThatThrownBy(() -> gateway.submit(command()))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("not configured");
  }

  @Test
  void emptyBatchIsANoOp() {
    TossPayoutGateway gateway = gateway(new TossPayoutProperties(null, "", ""));

    assertThat(gateway.submitAll(List.of())).isEmpty();
  }

  @Test
  void disabledTossRefusesPayoutsEvenWithKeys() {
    var creds = new FakeIntegrationCredentials().disable("toss");
    TossPayoutGateway gateway =
        new TossPayoutGateway(
            new TossPayoutProperties(null, "test_sk_x", "0".repeat(64)),
            creds,
            JsonMapper.builder().build(),
            Clock.systemUTC());

    assertThatThrownBy(() -> gateway.submit(command()))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("disabled");
  }

  private static TossPayoutGateway gateway(TossPayoutProperties properties) {
    return new TossPayoutGateway(
        properties,
        new FakeIntegrationCredentials(),
        JsonMapper.builder().build(),
        Clock.systemUTC());
  }

  private static Command command() {
    return new Command(UUID.randomUUID(), "004", "12345678901234", 10_000L);
  }
}
