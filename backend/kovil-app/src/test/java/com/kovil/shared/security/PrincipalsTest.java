package com.kovil.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class PrincipalsTest {

  @Test
  void subjectIsPublicUuid() {
    UUID id = UUID.randomUUID();

    assertThat(Principals.publicId(jwt(id.toString(), List.of("CUSTOMER")))).isEqualTo(id);
  }

  @Test
  void nonUuidSubjectIsRejected() {
    assertThatThrownBy(() -> Principals.publicId(jwt("user", List.of())))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void hasRoleReadsRolesClaim() {
    Jwt jwt = jwt(UUID.randomUUID().toString(), List.of("ADMIN", "CUSTOMER"));

    assertThat(Principals.hasRole(jwt, Role.ADMIN)).isTrue();
    assertThat(Principals.hasRole(jwt, Role.DEVELOPER)).isFalse();
  }

  @Test
  void missingRolesClaimMeansNoRoles() {
    Jwt jwt =
        Jwt.withTokenValue("t")
            .header("alg", "ES256")
            .subject(UUID.randomUUID().toString())
            .build();

    assertThat(Principals.hasRole(jwt, Role.CUSTOMER)).isFalse();
  }

  private static Jwt jwt(String subject, List<String> roles) {
    return Jwt.withTokenValue("t")
        .header("alg", "ES256")
        .subject(subject)
        .claim("roles", roles)
        .build();
  }
}
