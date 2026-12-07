package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class CriticalGuardTest {

  private static final StepUpVerifier SATISFIED = (actor, token) -> true;
  private static final StepUpVerifier MISSING = (actor, token) -> false;

  @Test
  void adminIsForbiddenOnCriticalKeys() {
    Actor admin = new Actor(1L, Set.of(Role.ADMIN));
    assertThatThrownBy(() -> CriticalGuard.require(admin, SATISFIED, "t"))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
  }

  @Test
  void developerWithoutStepUpGets412() {
    Actor dev = new Actor(1L, Set.of(Role.DEVELOPER));
    assertThatThrownBy(() -> CriticalGuard.require(dev, MISSING, null))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.PRECONDITION_FAILED));
  }

  @Test
  void developerWithStepUpPasses() {
    Actor dev = new Actor(1L, Set.of(Role.DEVELOPER));
    assertThatCode(() -> CriticalGuard.require(dev, SATISFIED, "t")).doesNotThrowAnyException();
  }
}
