package com.kovil.rbac.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.kovil.rbac.SellerAccess;
import com.kovil.rbac.SellerAccessStubs;
import com.kovil.rbac.SellerStaffRole;
import com.kovil.shared.error.ProblemException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

/** S-04: staff act for their store only within their staff role's permissions. */
class SellerAccessGuardTest {

  private static final long STORE = 55L;
  private static final long STAFF = 77L;

  private final SellerAccess access = mock(SellerAccess.class);
  private final SellerAccessGuard guard = new SellerAccessGuard(access);

  @Test
  void staffIsAllowedOnlyTheirRolePermissions() {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.ORDERS_CS);

    assertThat(guard.allows(user(STAFF), "seller:orders:write")).isTrue();
    assertThat(guard.allows(user(STAFF), "seller:cs:write")).isTrue();
    assertThat(guard.allows(user(STAFF), "seller:products:write")).isFalse();
    assertThat(guard.allows(user(STAFF), "seller:settlement:read")).isFalse();
  }

  @Test
  void staffActsForTheirStoreNotThemselves() {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.PRODUCTS);

    assertThat(guard.actingSeller(user(STAFF), "seller:products:write")).isEqualTo(STORE);
  }

  @Test
  void staffWithoutThePermissionIsForbidden() {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.PRODUCTS);

    assertThatThrownBy(() -> guard.actingSeller(user(STAFF), "seller:orders:write"))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void customerIsNeitherAllowedNorResolved() {
    SellerAccessStubs.none(access, STAFF);

    assertThat(guard.allows(user(STAFF), "seller:orders:write")).isFalse();
    assertThatThrownBy(() -> guard.actingSeller(user(STAFF), "seller:orders:write"))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void sellerRoleOwnerActsForItselfWithoutAStaffLookup() {
    Authentication owner = user(STORE, "ROLE_SELLER");

    assertThat(guard.actingSeller(owner, "seller:orders:write")).isEqualTo(STORE);
    verifyNoInteractions(access);
  }

  @Test
  void anonymousOrMalformedPrincipalIsNeverAllowed() {
    Authentication anonymous =
        new AnonymousAuthenticationToken(
            "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));

    assertThat(guard.allows(anonymous, "seller:orders:write")).isFalse();
    assertThat(guard.allows(null, "seller:orders:write")).isFalse();
    assertThat(
            guard.allows(
                UsernamePasswordAuthenticationToken.authenticated("not-a-number", null, List.of()),
                "seller:orders:write"))
        .isFalse();
    verifyNoInteractions(access);
  }

  private static Authentication user(long id, String... authorities) {
    return UsernamePasswordAuthenticationToken.authenticated(
        String.valueOf(id), null, AuthorityUtils.createAuthorityList(authorities));
  }
}
