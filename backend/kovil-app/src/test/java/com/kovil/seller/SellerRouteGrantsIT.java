package com.kovil.seller;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). The seeded role_permission table must keep every authority that guards a
 * /v1/seller/** route away from CUSTOMER: a customer reaches seller mode only after approval adds
 * the SELLER role, never through a customer grant.
 */
class SellerRouteGrantsIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;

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
  }

  @Test
  void customerHoldsNoSellerRouteAuthority() {
    Set<String> leaked = new TreeSet<>(sellerRouteAuthorities());
    leaked.retainAll(granted("CUSTOMER"));
    assertThat(leaked).as("seller route authorities granted to CUSTOMER").isEmpty();
  }

  @Test
  void sellerHoldsEverySellerRouteAuthority() {
    Set<String> missing = new TreeSet<>(sellerRouteAuthorities());
    missing.removeAll(granted("SELLER"));
    assertThat(missing).as("seller route authorities the SELLER role lacks").isEmpty();
  }

  private static Set<String> sellerRouteAuthorities() {
    Set<String> out = new TreeSet<>();
    List<SellerRoutes.Route> routes = SellerRoutes.all();
    routes.forEach(route -> out.addAll(route.authorities()));
    assertThat(out).isNotEmpty();
    return out;
  }

  private static Set<String> granted(String role) {
    return jdbc.sql("SELECT permission FROM role_permission WHERE role = :r")
        .param("r", role)
        .query(String.class)
        .set();
  }
}
