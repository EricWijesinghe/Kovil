package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.rbac.MigrationSeeds;
import com.kovil.rbac.RolePermissionService;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Real converter over the migration seeds: permissions come from roles, not from the token. */
class JwtAuthoritiesTest {

  private final RolePermissionService perms = mock(RolePermissionService.class);
  private final UserAccounts accounts = mock(UserAccounts.class);

  @BeforeEach
  void grantsAsSeeded() {
    Map<Role, Set<String>> seeds = MigrationSeeds.grants();
    when(perms.permissionsFor(anyCollection(), anyLong()))
        .thenAnswer(
            inv -> {
              Collection<Role> roles = inv.getArgument(0);
              return roles.stream()
                  .flatMap(r -> seeds.getOrDefault(r, Set.of()).stream())
                  .collect(Collectors.toSet());
            });
  }

  @Test
  void customerPlacesOrdersButCannotApprovePayouts() {
    Set<String> auth = authoritiesFor("CUSTOMER");

    assertThat(auth).contains("ROLE_CUSTOMER", "order:place", "payment:confirm");
    assertThat(auth).doesNotContain("payout:approve", "setting:critical:write");
  }

  @Test
  void sellerGetsSellerOrderPermissions() {
    Set<String> auth = authoritiesFor("CUSTOMER", "SELLER");

    assertThat(auth).contains("seller:order:read", "seller:order:write", "seller:product:write");
    assertThat(auth).doesNotContain("payout:approve");
  }

  @Test
  void adminLacksCriticalSettingWrite() {
    Set<String> auth = authoritiesFor("ADMIN");

    assertThat(auth).contains("ROLE_ADMIN", "payout:approve", "setting:write");
    assertThat(auth).doesNotContain("setting:critical:write");
  }

  @Test
  void financeProposesAndApprovesPayoutsButCannotWriteCriticalSettings() {
    Set<String> auth = authoritiesFor("FINANCE");

    assertThat(auth).contains("ROLE_FINANCE", "payout:propose", "payout:approve");
    assertThat(auth).doesNotContain("setting:critical:write");
  }

  @Test
  void developerHoldsCriticalSettingWrite() {
    assertThat(authoritiesFor("DEVELOPER")).contains("setting:critical:write");
  }

  private Set<String> authoritiesFor(String... roles) {
    UUID subject = UUID.randomUUID();
    when(accounts.findByPublicId(subject))
        .thenReturn(
            Optional.of(
                new UserAccount(
                    7L, subject, "Kim", "ko", UserStatus.ACTIVE, Set.of(Role.CUSTOMER))));
    Jwt jwt =
        Jwt.withTokenValue("t")
            .header("alg", "none")
            .subject(subject.toString())
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(60))
            .claim("roles", List.of(roles))
            .build();
    JwtAuthenticationToken token =
        (JwtAuthenticationToken) SecurityConfig.jwtConverter(accounts, perms).convert(jwt);
    return token.getAuthorities().stream()
        .map(GrantedAuthority::getAuthority)
        .collect(Collectors.toSet());
  }
}
