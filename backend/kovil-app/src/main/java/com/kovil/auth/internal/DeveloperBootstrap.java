package com.kovil.auth.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.util.Optional;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Grants DEVELOPER to the configured account on its first session, but only while no DEVELOPER
 * exists. Idempotent: once a DEVELOPER exists, or the account already has the role, nothing is
 * written. Each grant is audited.
 */
@Component
@EnableConfigurationProperties(DeveloperBootstrapProperties.class)
class DeveloperBootstrap {

  static final String ACTION = "role.bootstrapped";

  private final DeveloperBootstrapProperties props;
  private final UserAccounts accounts;
  private final AuditWriter audit;

  DeveloperBootstrap(DeveloperBootstrapProperties props, UserAccounts accounts, AuditWriter audit) {
    this.props = props;
    this.accounts = accounts;
    this.audit = audit;
  }

  /** Returns the account as it stands after the check (re-read when a grant was written). */
  @Transactional
  UserAccount apply(UserAccount user) {
    if (!isConfiguredAccount(user) || user.roles().contains(Role.DEVELOPER)) {
      return user;
    }
    if (accounts.anyHolds(Role.DEVELOPER)
        || !accounts.grantRoleIfAbsent(user.id(), Role.DEVELOPER)) {
      return user;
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
    return accounts.require(user.publicId());
  }

  private boolean isConfiguredAccount(UserAccount user) {
    String email = props.email();
    if (email == null || email.isBlank()) {
      return false;
    }
    Optional<UserAccount> owner = accounts.findByEmail(email);
    return owner.isPresent() && owner.get().id() == user.id();
  }
}
