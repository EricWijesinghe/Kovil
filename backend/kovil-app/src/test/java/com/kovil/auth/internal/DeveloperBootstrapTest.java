package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DeveloperBootstrapTest {

  private static final String EMAIL = "EricWijesinghe@hotmail.com";
  private static final String NAME = "Eric Wijesinghe";

  private UserAccounts accounts;
  private AuditWriter audit;
  private UserAccount owner;

  @BeforeEach
  void setUp() {
    accounts = mock(UserAccounts.class);
    audit = mock(AuditWriter.class);
    owner = account(7L, Role.CUSTOMER);
    when(accounts.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
    when(accounts.require(owner.publicId())).thenReturn(account(7L, Role.CUSTOMER, Role.DEVELOPER));
  }

  @Test
  void grantsOnFirstLoginWhenNoDeveloperExists() {
    when(accounts.anyHolds(Role.DEVELOPER)).thenReturn(false);
    when(accounts.grantRoleIfAbsent(7L, Role.DEVELOPER)).thenReturn(true);

    UserAccount after = bootstrap(EMAIL).apply(owner);

    assertThat(after.roles()).contains(Role.DEVELOPER);
    verify(accounts).updateName(owner.publicId(), NAME);
    verify(audit).append(any(AuditEvent.class));
  }

  @Test
  void noopForAnyOtherAccount() {
    UserAccount other = account(8L, Role.CUSTOMER);

    assertThat(bootstrap(EMAIL).apply(other)).isSameAs(other);
    verify(accounts, never()).grantRoleIfAbsent(anyLong(), any());
  }

  @Test
  void noopWhenADeveloperAlreadyExists() {
    when(accounts.anyHolds(Role.DEVELOPER)).thenReturn(true);

    assertThat(bootstrap(EMAIL).apply(owner)).isSameAs(owner);
    verify(accounts, never()).grantRoleIfAbsent(anyLong(), any());
  }

  @Test
  void idempotentWhenTheGrantAlreadyExists() {
    when(accounts.anyHolds(Role.DEVELOPER)).thenReturn(false);
    when(accounts.grantRoleIfAbsent(7L, Role.DEVELOPER)).thenReturn(false);

    assertThat(bootstrap(EMAIL).apply(owner)).isSameAs(owner);
    verify(audit, never()).append(any());
    verify(accounts, never()).updateName(any(), eq(NAME));
  }

  @Test
  void disabledWhenEmailIsBlank() {
    assertThat(bootstrap("  ").apply(owner)).isSameAs(owner);
    assertThat(bootstrap(null).apply(owner)).isSameAs(owner);
    verify(accounts, never()).findByEmail(any());
  }

  private DeveloperBootstrap bootstrap(String email) {
    return new DeveloperBootstrap(new DeveloperBootstrapProperties(email, NAME), accounts, audit);
  }

  private static UserAccount account(long id, Role... roles) {
    return new UserAccount(
        id,
        UUID.nameUUIDFromBytes(("u" + id).getBytes()),
        "Eric",
        "en",
        UserStatus.ACTIVE,
        Set.of(roles));
  }
}
