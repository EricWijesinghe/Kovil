package com.kovil.security;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Entry gate for finance actions (refunds, settlement, forced-refund approval). Needs the FINANCE
 * role, a PC browser, and a live TOTP-backed step-up token spent for this call (ADR-056).
 */
@Component
public class FinanceGate {

  public static final String PC_ONLY_CODE = "finance_pc_only";

  private static final Pattern MOBILE =
      Pattern.compile("Android|iPhone|iPad|iPod|Mobile|Windows Phone", Pattern.CASE_INSENSITIVE);

  private final StepUpVerifier verifier;

  public FinanceGate(StepUpVerifier verifier) {
    this.verifier = verifier;
  }

  /** Throws 403 unless the caller is FINANCE, on PC, and presents a fresh unused step-up token. */
  public void enforce(Actor actor, String userAgent, String stepUpToken) {
    if (!actor.hasRole(Role.FINANCE)) {
      throw ProblemException.forbidden("finance role required");
    }
    if (isMobile(userAgent)) {
      throw new ProblemException(HttpStatus.FORBIDDEN, PC_ONLY_CODE, "finance is PC-only");
    }
    if (!verifier.consume(actor, stepUpToken)) {
      throw new ProblemException(HttpStatus.FORBIDDEN, StepUpGate.STEP_UP_CODE, "step-up required");
    }
  }

  public static boolean isMobile(String userAgent) {
    return userAgent != null && MOBILE.matcher(userAgent).find();
  }
}
