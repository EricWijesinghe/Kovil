package com.kovil.auth.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Grants DEVELOPER to the configured account, once, and only when every gate holds: the bootstrap
 * is armed (token set), the sign-in proves the inbox (email OTP), the presented token matches, the
 * account has TOTP or a passkey, and no DEVELOPER exists yet. Each grant is audited and logged as a
 * security alarm.
 */
@Component
@EnableConfigurationProperties(DeveloperBootstrapProperties.class)
class DeveloperBootstrap {

  private static final Logger log = LoggerFactory.getLogger(DeveloperBootstrap.class);
  static final String ACTION = "role.bootstrap_granted";

  private final DeveloperBootstrapProperties props;
  private final UserAccounts accounts;
  private final IdentityRepository identities;
  private final PasskeyRepository passkeys;
  private final AuditWriter audit;

  DeveloperBootstrap(
      DeveloperBootstrapProperties props,
      UserAccounts accounts,
      IdentityRepository identities,
      PasskeyRepository passkeys,
      AuditWriter audit) {
    this.props = props;
    this.accounts = accounts;
    this.identities = identities;
    this.passkeys = passkeys;
    this.audit = audit;
  }

  /**
   * True when this sign-in granted DEVELOPER. Callers must not treat the session as usable then.
   */
  @Transactional
  boolean grantIfEligible(UserAccount user, LoginEvents.Method method, String presentedToken) {
    if (!isArmed() || method != LoginEvents.Method.EMAIL_OTP) {
      return false;
    }
    if (!tokenMatches(presentedToken) || !isConfiguredAccount(user)) {
      return false;
    }
    if (user.roles().contains(Role.DEVELOPER) || accounts.anyHolds(Role.DEVELOPER)) {
      return false;
    }
    if (!hasMfa(user.id())) {
      log.info("DEVELOPER bootstrap pending: enrol a passkey or TOTP, then sign in again");
      return false;
    }
    if (!accounts.grantRoleIfAbsent(user.id(), Role.DEVELOPER)) {
      return false;
    }
    accounts.updateName(user.publicId(), props.displayName());
    audit.append(
        new AuditEvent(
            user.id(),
            null,
            ACTION,
            "user",
            user.publicId().toString(),
            null,
            null,
            "{\"role\":\"DEVELOPER\"}"));
    log.warn("SECURITY ALARM: DEVELOPER bootstrap granted to user id={}", user.id());
    return true;
  }

  private boolean isArmed() {
    return isSet(props.token()) && isSet(props.email());
  }

  private boolean tokenMatches(String presented) {
    return presented != null
        && MessageDigest.isEqual(
            presented.getBytes(StandardCharsets.UTF_8),
            props.token().getBytes(StandardCharsets.UTF_8));
  }

  private boolean isConfiguredAccount(UserAccount user) {
    if (user.status() != UserStatus.ACTIVE) {
      return false;
    }
    Optional<UserAccount> owner = accounts.findByEmail(props.email());
    return owner.isPresent() && owner.get().id() == user.id();
  }

  private boolean hasMfa(long userId) {
    return identities.hasTotp(userId) || passkeys.hasAnyForUser(userId);
  }

  private static boolean isSet(String value) {
    return value != null && !value.isBlank();
  }
}
