package com.kovil.rbac.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.rbac.RolePermissionService;
import com.kovil.rbac.api.MePermissionsController.MyPermissions;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

class MePermissionsControllerTest {

  @Test
  void returnsSortedRolesAndExpandedPermissionsForCaller() {
    RolePermissionService perms = mock(RolePermissionService.class);
    when(perms.permissionsFor(anyCollection(), anyLong()))
        .thenReturn(Set.of("setting:read", "flag:read"));
    Authentication caller =
        new UsernamePasswordAuthenticationToken(
            "5", null, AuthorityUtils.createAuthorityList("ROLE_SELLER", "ROLE_CUSTOMER"));

    MyPermissions out = new MePermissionsController(perms).mine(caller);

    assertThat(out.roles()).containsExactly("CUSTOMER", "SELLER");
    assertThat(out.permissions()).containsExactly("flag:read", "setting:read");
  }
}
