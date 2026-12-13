package com.kovil.auth.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserStatus;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * First-time MFA for console staff granted a role after the DEVELOPER bootstrap. An ACTIVE account
 * holding a console role (STAFF, FINANCE, ADMIN, DEVELOPER) with no TOTP and no passkey, which has
 * just proved its inbox with an email code, may get the same enrollment-only session as the
 * bootstrap (TOTP setup/confirm and logout, 10 minutes, no refresh). Every other case answers one
 * generic 401, so the response shape never tells staff from non-staff. Each session is audited.
 */
@Component
class StaffEnrollment {

  private static final Logger log = LoggerFactory.getLogger(StaffEnrollment.class);
  static final String ACTION = "auth.staff_enrollment_session";

  private final IdentityRepository identities;
  private final PasskeyRepository passkeys;
  private final AuditWriter audit;
  private final RateLimiter limiter;

  StaffEnrollment(
      IdentityRepository identities,
      PasskeyRepository passkeys,
      AuditWriter audit,
      RateLimiter limiter) {
    this.identities = identities;
    this.passkeys = passkeys;
    this.audit = audit;
    this.limiter = limiter;
  }

  /** Per-IP throttle, consumed before the email code is checked. */
  void throttle(ClientInfo info) {
    limiter.consume(info.ip(), AuthRateLimits.STAFF_ENROLL);
  }

  /**
   * Returns the account when it may enrol, after auditing; otherwise throws the generic 401. The
   * caller must already have verified the email code for this account's address.
   */
  UserAccount requireEligible(Optional<UserAccount> account) {
    UserAccount user = account.filter(this::eligible).orElseThrow(OtpLoginService::invalid);
    audit.append(
        new AuditEvent(
            user.id(),
            null,
            ACTION,
            "user",
            user.publicId().toString(),
            null,
            null,
            "{\"scope\":\"" + TokenService.ENROLL_SCOPE + "\"}"));
    log.warn("SECURITY: staff first-time MFA enrollment session for user id={}", user.id());
    return user;
  }

  private boolean eligible(UserAccount user) {
    return user.status() == UserStatus.ACTIVE
        && SessionService.isConsoleStaff(user)
        && !identities.hasTotp(user.id())
        && !passkeys.hasAnyForUser(user.id());
  }
}
