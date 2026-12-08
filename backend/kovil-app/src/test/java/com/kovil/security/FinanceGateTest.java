package com.kovil.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FinanceGateTest {

  private static final String PC = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120";
  private static final String PHONE = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0) Mobile/15E148";
  private static final Actor FINANCE_USER = new Actor(7L, Set.of(Role.FINANCE));

  @Test
  void financeOnPcWithFreshTokenPasses() {
    FinanceGate gate = new FinanceGate(new SpendOnce("t1"));
    gate.enforce(FINANCE_USER, PC, "t1");
  }

  @Test
  void replayedTokenIsRefusedAsStepUpRequired() {
    FinanceGate gate = new FinanceGate(new SpendOnce("t1"));
    gate.enforce(FINANCE_USER, PC, "t1");
    assertThatThrownBy(() -> gate.enforce(FINANCE_USER, PC, "t1"))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("step-up required");
  }

  @Test
  void missingStepUpTokenIsRefused() {
    FinanceGate gate = new FinanceGate(new SpendOnce("t1"));
    assertThatThrownBy(() -> gate.enforce(FINANCE_USER, PC, null))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("step-up required");
  }

  @Test
  void mobileBrowserIsRefusedEvenWithValidToken() {
    FinanceGate gate = new FinanceGate(new SpendOnce("t1"));
    assertThatThrownBy(() -> gate.enforce(FINANCE_USER, PHONE, "t1"))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("PC-only");
  }

  @Test
  void adminWithoutFinanceRoleIsRefused() {
    FinanceGate gate = new FinanceGate(new SpendOnce("t1"));
    Actor admin = new Actor(8L, Set.of(Role.ADMIN));
    assertThatThrownBy(() -> gate.enforce(admin, PC, "t1"))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("finance role required");
  }

  @Test
  void detectsMobileUserAgents() {
    assertThat(FinanceGate.isMobile(PHONE)).isTrue();
    assertThat(FinanceGate.isMobile(PC)).isFalse();
    assertThat(FinanceGate.isMobile(null)).isFalse();
  }

  /** Fake verifier: accepts one token value, once, like the real spend-once store. */
  private static final class SpendOnce implements StepUpVerifier {
    private final String valid;
    private boolean spent;

    SpendOnce(String valid) {
      this.valid = valid;
    }

    @Override
    public boolean consume(Actor actor, String token) {
      if (spent || !valid.equals(token)) {
        return false;
      }
      spent = true;
      return true;
    }
  }
}
