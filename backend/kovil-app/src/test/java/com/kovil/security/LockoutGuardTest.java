package com.kovil.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.error.ProblemException;
import java.util.List;
import org.junit.jupiter.api.Test;

class LockoutGuardTest {

  private static final String CALLER = "10.1.2.3";

  @Test
  void refusesAllowlistThatExcludesCaller() {
    assertThatThrownBy(() -> LockoutGuard.checkAllowlist(List.of("192.168.0.0/16"), CALLER))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("current IP");
  }

  @Test
  void acceptsAllowlistThatKeepsCallerOrIsEmpty() {
    assertThatCode(() -> LockoutGuard.checkAllowlist(List.of("10.0.0.0/8"), CALLER))
        .doesNotThrowAnyException();
    assertThatCode(() -> LockoutGuard.checkAllowlist(List.of(), CALLER)).doesNotThrowAnyException();
  }

  @Test
  void rejectsMalformedAllowlistAsValidation() {
    assertThatThrownBy(() -> LockoutGuard.checkAllowlist(List.of("nope"), CALLER))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("invalid CIDR");
  }

  @Test
  void refusesMfaRaiseWithoutCallerTotp() {
    assertThatThrownBy(() -> LockoutGuard.checkMfaRaise(false, true, false))
        .isInstanceOf(ProblemException.class);
    assertThatCode(() -> LockoutGuard.checkMfaRaise(false, true, true)).doesNotThrowAnyException();
    assertThatCode(() -> LockoutGuard.checkMfaRaise(true, false, false)).doesNotThrowAnyException();
  }
}
