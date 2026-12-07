package com.kovil.security;

import com.kovil.shared.error.ProblemException;
import java.util.Collection;
import org.springframework.http.HttpStatus;

/** Refuses security changes that would lock the caller out. Pure, no I/O. */
public final class LockoutGuard {

  static final String CODE = "LOCKOUT_GUARD";
  static final String VALIDATION = "VALIDATION_FAILED";

  private LockoutGuard() {}

  /** An empty allowlist means open. A non-empty one must hold the caller's current IP. */
  public static void checkAllowlist(Collection<String> proposed, String callerIp) {
    if (proposed.stream().anyMatch(c -> !CidrMatcher.valid(c))) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, VALIDATION, "invalid CIDR entry");
    }
    if (proposed.isEmpty() || CidrMatcher.anyContains(proposed, callerIp)) {
      return;
    }
    throw locked("ip allowlist would exclude your current IP");
  }

  /** Raising the admin MFA requirement is refused unless the caller already holds TOTP. */
  public static void checkMfaRaise(
      boolean wasRequired, boolean nowRequired, boolean callerHasTotp) {
    if (nowRequired && !wasRequired && !callerHasTotp) {
      throw locked("enroll TOTP before requiring MFA for admins");
    }
  }

  private static ProblemException locked(String detail) {
    return ProblemException.conflict(CODE, detail);
  }
}
