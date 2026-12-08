package com.kovil.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class RoleTest {

  @Test
  void hierarchyIsDeveloperDownToCustomer() {
    assertThat(Arrays.asList(Role.values()))
        .containsExactly(
            Role.DEVELOPER, Role.ADMIN, Role.FINANCE, Role.STAFF, Role.SELLER, Role.CUSTOMER);
  }

  @Test
  void namesRoundTrip() {
    for (Role role : Role.values()) {
      assertThat(Role.valueOf(role.name())).isSameAs(role);
    }
  }
}
