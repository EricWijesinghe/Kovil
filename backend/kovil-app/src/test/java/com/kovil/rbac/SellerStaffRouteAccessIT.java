package com.kovil.rbac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.seller.SellerRoutes;
import com.kovil.shared.error.ProblemException;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

/**
 * Needs Docker (CI). S-04 against real seller_profiles and seller_staff rows: for every /v1/seller
 * route that admits staff, each staff role is allowed exactly when it grants the route's staff
 * permission, always acts for the store that employs it, and a plain customer is refused.
 */
class SellerStaffRouteAccessIT extends PostgresIntegrationTest {

  private static final AtomicLong SEQ = new AtomicLong();

  private static JdbcClient jdbc;
  private static SellerStaffRepository repo;
  private static SellerAccessGuard guard;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    repo = new SellerStaffRepository(jdbc);
    guard = new SellerAccessGuard(new SellerAccess(repo));
  }

  @Test
  void everyStaffRouteFollowsTheStaffRoleGrants() {
    List<SellerRoutes.Route> routes =
        SellerRoutes.all().stream().filter(r -> !r.staffPermissions().isEmpty()).toList();
    assertThat(routes).hasSizeGreaterThan(30);
    long store = approvedSeller();

    for (SellerStaffRole role : SellerStaffRole.values()) {
      long staff = newUser();
      repo.insert(store, staff, role, store);
      for (SellerRoutes.Route route : routes) {
        String permission = route.staffPermissions().iterator().next();
        boolean granted = role.permissions().contains(permission);
        assertThat(guard.allows(auth(staff), permission))
            .as(role + " on " + route.describe())
            .isEqualTo(granted);
        if (granted) {
          assertThat(guard.actingSeller(auth(staff), permission)).isEqualTo(store);
        } else {
          assertThatThrownBy(() -> guard.actingSeller(auth(staff), permission))
              .isInstanceOf(ProblemException.class);
        }
      }
    }
  }

  @Test
  void customerIsRefusedOnEveryStaffRoute() {
    long customer = newUser();
    SellerRoutes.all().stream()
        .flatMap(route -> route.staffPermissions().stream())
        .distinct()
        .forEach(
            permission -> {
              assertThat(guard.allows(auth(customer), permission)).isFalse();
              assertThatThrownBy(() -> guard.actingSeller(auth(customer), permission))
                  .isInstanceOf(ProblemException.class);
            });
  }

  private static Authentication auth(long userId) {
    return UsernamePasswordAuthenticationToken.authenticated(
        String.valueOf(userId), null, List.of());
  }

  private static long approvedSeller() {
    long user = newUser();
    jdbc.sql("INSERT INTO seller_profiles (user_id, shop_name, status) VALUES (:u, :s, 'APPROVED')")
        .param("u", user)
        .param("s", "staff-route-shop-" + SEQ.incrementAndGet())
        .update();
    return user;
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", String.format("+821074%06d", SEQ.incrementAndGet()))
        .query(Long.class)
        .single();
  }
}
