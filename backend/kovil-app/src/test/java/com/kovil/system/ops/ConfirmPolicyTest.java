package com.kovil.system.ops;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.system.ops.ConfirmPolicy.DangerDirection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class ConfirmPolicyTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "checkout.enabled",
        "payments.enabled",
        "ads.enabled",
        "ai.enabled",
        "notify.push.enabled",
        "notify.alimtalk.enabled",
        "sms.enabled"
      })
  void turningAKillSwitchOffIsAlwaysRoutedDirectly(String key) {
    JsonNode off = json("false");

    assertThat(ConfirmPolicy.isKillOff(key, off)).isTrue();
    assertThat(ConfirmPolicy.direction(key, json("true"), off)).isEqualTo(DangerDirection.DOWN);
  }

  @Test
  void turningAKillSwitchOnIsNotAKillOff() {
    assertThat(ConfirmPolicy.isKillOff("checkout.enabled", json("true"))).isFalse();
    assertThat(ConfirmPolicy.direction("checkout.enabled", json("false"), json("true")))
        .isEqualTo(DangerDirection.NONE);
  }

  @Test
  void raisingMinVersionIsUpAndLoweringIsNot() {
    String key = "app.min_version.customer_android";

    assertThat(ConfirmPolicy.direction(key, json("\"1.2.0\""), json("\"1.3.0\"")))
        .isEqualTo(DangerDirection.UP);
    assertThat(ConfirmPolicy.direction(key, json("\"1.9.0\""), json("\"1.10.0\"")))
        .isEqualTo(DangerDirection.UP);
    assertThat(ConfirmPolicy.direction(key, json("\"1.3.0\""), json("\"1.2.0\"")))
        .isEqualTo(DangerDirection.NONE);
  }

  @Test
  void hardModeIsUpAndMaintenanceToggleIsNotDangerous() {
    assertThat(
            ConfirmPolicy.direction(OpsKeys.FORCE_UPDATE_MODE, json("\"soft\""), json("\"hard\"")))
        .isEqualTo(DangerDirection.UP);
    assertThat(ConfirmPolicy.direction(OpsKeys.MAINTENANCE_ON, json("false"), json("true")))
        .isEqualTo(DangerDirection.NONE);
  }

  private static JsonNode json(String raw) {
    return JsonMapper.shared().readTree(raw);
  }
}
