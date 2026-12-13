package com.kovil.rbac;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RoleGuardTest {

  private static final long ME = 1L;
  private static final long OTHER = 2L;

  @Test
  void nobodyEditsOwnRoles() {
    Actor developer = new Actor(ME, Set.of(Role.DEVELOPER));
    assertThatThrownBy(() -> RoleGuard.check(developer, ME, Role.STAFF))
        .isInstanceOf(ProblemException.class)
        .hasMessageContaining("own roles");
  }

  @Test
  void adminCannotGrantDeveloper() {
    Actor admin = new Actor(ME, Set.of(Role.ADMIN));
    assertThatThrownBy(() -> RoleGuard.check(admin, OTHER, Role.DEVELOPER))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void adminMayAddAdmins() {
    Actor admin = new Actor(ME, Set.of(Role.ADMIN));
    assertThatCode(() -> RoleGuard.check(admin, OTHER, Role.ADMIN)).doesNotThrowAnyException();
  }

  @Test
  void adminCannotChangeAPeerAdminOrDeveloperAccount() {
    Actor admin = new Actor(ME, Set.of(Role.ADMIN));
    for (Role held : new Role[] {Role.ADMIN, Role.DEVELOPER}) {
      assertThatThrownBy(() -> RoleGuard.checkTarget(admin, List.of(held)))
          .isInstanceOf(ProblemException.class);
    }
    assertThatCode(() -> RoleGuard.checkTarget(admin, List.of(Role.STAFF, Role.CUSTOMER)))
        .doesNotThrowAnyException();
  }

  @Test
  void developerMayChangeAnyAccount() {
    Actor developer = new Actor(ME, Set.of(Role.DEVELOPER));
    assertThatCode(() -> RoleGuard.checkTarget(developer, List.of(Role.DEVELOPER)))
        .doesNotThrowAnyException();
  }

  @Test
  void adminMayGrantStaffSellerCustomer() {
    Actor admin = new Actor(ME, Set.of(Role.ADMIN));
    for (Role r : new Role[] {Role.STAFF, Role.SELLER, Role.CUSTOMER}) {
      assertThatCode(() -> RoleGuard.check(admin, OTHER, r)).doesNotThrowAnyException();
    }
  }

  @Test
  void developerMayGrantAnyRoleToOthers() {
    Actor developer = new Actor(ME, Set.of(Role.DEVELOPER));
    assertThatCode(() -> RoleGuard.check(developer, OTHER, Role.ADMIN)).doesNotThrowAnyException();
    assertThatCode(() -> RoleGuard.check(developer, OTHER, Role.DEVELOPER))
        .doesNotThrowAnyException();
  }

  @Test
  void staffCannotGrantAnything() {
    Actor staff = new Actor(ME, Set.of(Role.STAFF));
    assertThatThrownBy(() -> RoleGuard.check(staff, OTHER, Role.CUSTOMER))
        .isInstanceOf(ProblemException.class);
  }
}
