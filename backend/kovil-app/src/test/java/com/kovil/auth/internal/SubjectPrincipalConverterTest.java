package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.rbac.RolePermissionService;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class SubjectPrincipalConverterTest {

  private final UserAccounts accounts = mock(UserAccounts.class);
  private final RolePermissionService perms = mock(RolePermissionService.class);
  private final SubjectPrincipalConverter converter =
      new SubjectPrincipalConverter(accounts, perms);

  @Test
  void principalNameIsInternalIdForActiveAccount() {
    UUID publicId = UUID.randomUUID();
    givenAccount(publicId, UserStatus.ACTIVE);

    JwtAuthenticationToken token =
        (JwtAuthenticationToken) converter.convert(jwt(publicId.toString()));

    assertThat(token.getName()).isEqualTo("42");
  }

  @Test
  void unknownSubjectIsRejected() {
    UUID publicId = UUID.randomUUID();
    when(accounts.findByPublicId(publicId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> converter.convert(jwt(publicId.toString())))
        .isInstanceOf(InvalidBearerTokenException.class);
  }

  @Test
  void lockedAccountIsRejected() {
    UUID publicId = UUID.randomUUID();
    givenAccount(publicId, UserStatus.LOCKED);

    assertThatThrownBy(() -> converter.convert(jwt(publicId.toString())))
        .isInstanceOf(InvalidBearerTokenException.class);
  }

  @Test
  void nonUuidSubjectIsRejectedWithoutLookup() {
    assertThatThrownBy(() -> converter.convert(jwt("42")))
        .isInstanceOf(InvalidBearerTokenException.class);
  }

  private void givenAccount(UUID publicId, UserStatus status) {
    when(accounts.findByPublicId(publicId))
        .thenReturn(
            Optional.of(
                new UserAccount(42L, publicId, "Kim", "ko", status, Set.of(Role.CUSTOMER))));
  }

  private static Jwt jwt(String subject) {
    return Jwt.withTokenValue("t")
        .header("alg", "none")
        .subject(subject)
        .issuedAt(Instant.now())
        .expiresAt(Instant.now().plusSeconds(60))
        .claim("roles", java.util.List.of("CUSTOMER"))
        .build();
  }
}
