package com.kovil.rbac;

import static com.kovil.shared.security.Permissions.AUDIT_READ;
import static com.kovil.shared.security.Permissions.SETTING_CRITICAL_WRITE;
import static com.kovil.shared.security.Permissions.SETTING_READ;
import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.shared.security.Role;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RolePermissionServiceTest {

  private static final Set<String> CATALOG =
      Set.of(AUDIT_READ, SETTING_READ, SETTING_CRITICAL_WRITE);

  @Test
  void developerHoldsEveryCatalogPermission() {
    Set<String> held =
        RolePermissionService.implicitFor(List.of(Role.DEVELOPER), CATALOG, Set.of());

    assertThat(held).containsExactlyInAnyOrderElementsOf(CATALOG);
  }

  @Test
  void adminHoldsEveryCatalogPermissionExceptCriticalSettings() {
    Set<String> held = RolePermissionService.implicitFor(List.of(Role.ADMIN), CATALOG, Set.of());

    assertThat(held).containsExactlyInAnyOrder(AUDIT_READ, SETTING_READ);
  }

  @Test
  void staffGetsOnlyExplicitGrants() {
    Set<String> held =
        RolePermissionService.implicitFor(List.of(Role.STAFF), CATALOG, Set.of(AUDIT_READ));

    assertThat(held).containsExactly(AUDIT_READ);
  }

  @Test
  void adminKeepsExplicitGrantsOnlyUnionedWithImplicit() {
    Set<String> held =
        RolePermissionService.implicitFor(
            List.of(Role.ADMIN, Role.STAFF), CATALOG, Set.of(SETTING_READ));

    assertThat(held).containsExactlyInAnyOrder(AUDIT_READ, SETTING_READ);
  }
}
