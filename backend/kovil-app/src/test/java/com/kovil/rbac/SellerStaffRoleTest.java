package com.kovil.rbac;

import static com.kovil.shared.security.Permissions.SELLER_CS_WRITE;
import static com.kovil.shared.security.Permissions.SELLER_ORDERS_WRITE;
import static com.kovil.shared.security.Permissions.SELLER_PRODUCTS_WRITE;
import static com.kovil.shared.security.Permissions.SELLER_SETTLEMENT_READ;
import static com.kovil.shared.security.Permissions.SELLER_STAFF_MANAGE;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Permission matrix: every staff role against every seller action (S-04). */
class SellerStaffRoleTest {

  private static final List<String> ACTIONS =
      List.of(
          SELLER_PRODUCTS_WRITE,
          SELLER_ORDERS_WRITE,
          SELLER_CS_WRITE,
          SELLER_SETTLEMENT_READ,
          SELLER_STAFF_MANAGE);

  private static final Map<SellerStaffRole, Set<String>> EXPECTED =
      Map.of(
          SellerStaffRole.REPRESENTATIVE, Set.copyOf(ACTIONS),
          SellerStaffRole.PRODUCTS, Set.of(SELLER_PRODUCTS_WRITE),
          SellerStaffRole.ORDERS_CS, Set.of(SELLER_ORDERS_WRITE, SELLER_CS_WRITE));

  static Stream<Arguments> matrix() {
    return Stream.of(SellerStaffRole.values())
        .flatMap(
            role ->
                ACTIONS.stream()
                    .map(
                        action ->
                            Arguments.of(
                                role, action, EXPECTED.get(role).contains(action))));
  }

  @ParameterizedTest(name = "{0} may {1}: {2}")
  @MethodSource("matrix")
  void grantsMatchMatrix(SellerStaffRole role, String action, boolean allowed) {
    assertThat(role.permissions().contains(action)).isEqualTo(allowed);
  }

  @Test
  void settlementAndStaffManagementAreRepresentativeOnly() {
    for (SellerStaffRole role : SellerStaffRole.values()) {
      boolean representative = role == SellerStaffRole.REPRESENTATIVE;
      assertThat(role.permissions().contains(SELLER_SETTLEMENT_READ)).isEqualTo(representative);
      assertThat(role.permissions().contains(SELLER_STAFF_MANAGE)).isEqualTo(representative);
    }
  }
}
