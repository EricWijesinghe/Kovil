package com.kovil.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.rbac.CapabilityRow;
import com.kovil.rbac.DangerDirection;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class StepUpGateTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final Actor DEV = new Actor(1L, Set.of(Role.DEVELOPER));
  private static final Actor ADMIN = new Actor(2L, Set.of(Role.ADMIN));
  private static final Actor STAFF = new Actor(3L, Set.of(Role.STAFF));
  private static final String TOKEN = "fresh";
  private static final CapabilityRow CRITICAL =
      new CapabilityRow(
          "security.session_idle_minutes", Role.ADMIN, Role.DEVELOPER, true, DangerDirection.UP);
  private static final CapabilityRow DANGER_UP =
      new CapabilityRow(
          "checkout.min_order_krw", Role.ADMIN, Role.ADMIN, false, DangerDirection.UP);

  private final StepUpGate gate = new StepUpGate((actor, token) -> TOKEN.equals(token));

  @Test
  void criticalWriteWithoutTokenAnswersStepUpRequired() {
    assertThatThrownBy(() -> gate.enforce(DEV, CRITICAL, num(60), num(90), null))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("step-up");
  }

  @Test
  void criticalWriteWithFreshTokenPasses() {
    assertThatCode(() -> gate.enforce(DEV, CRITICAL, num(60), num(90), TOKEN))
        .doesNotThrowAnyException();
  }

  @Test
  void nonPrivilegedCallerIsForbiddenNotPrompted() {
    assertThatThrownBy(() -> gate.enforce(STAFF, DANGER_UP, num(1), num(9), null))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("not writable");
    assertThatThrownBy(() -> gate.enforce(ADMIN, CRITICAL, num(60), num(90), null))
        .hasMessageContaining("not writable");
  }

  @Test
  void dangerousDirectionOnlyGatesMovesThatWay() {
    assertThat(StepUpGate.movesDangerously(DangerDirection.UP, num(10), num(20))).isTrue();
    assertThat(StepUpGate.movesDangerously(DangerDirection.UP, num(20), num(10))).isFalse();
    assertThat(StepUpGate.movesDangerously(DangerDirection.DOWN, num(20), num(10))).isTrue();
    assertThat(StepUpGate.movesDangerously(DangerDirection.NONE, num(1), num(99))).isFalse();
  }

  @Test
  void safeMoveOnNonCriticalKeyNeedsNoToken() {
    assertThatCode(() -> gate.enforce(ADMIN, DANGER_UP, num(20), num(10), null))
        .doesNotThrowAnyException();
  }

  @Test
  void dangerousMoveOnNonCriticalKeyNeedsToken() {
    assertThatThrownBy(() -> gate.enforce(ADMIN, DANGER_UP, num(10), num(20), null))
        .isInstanceOf(ProblemException.class);
  }

  private static JsonNode num(int v) {
    return JSON.valueToTree(v);
  }
}
