package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.seller.api.SellerDtos.SellerCounts;
import com.kovil.seller.api.SellerDtos.SellerStatus;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Seller list filter and counts against real Postgres (exposure blocks and suspensions). Needs
 * Docker.
 */
class SellerStatusIT extends PostgresIntegrationTest {

  private static final AtomicLong SEQ = new AtomicLong();
  private static JdbcClient jdbc;
  private static SellerRepository repo;
  private static long admin;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    repo = new SellerRepository(jdbc);
    admin = newUser();
  }

  @Test
  void filtersByDerivedStatusAndCountsAgree() {
    SellerCounts before = repo.counts();
    long active = seller("active", false, false);
    long restricted = seller("restricted", true, false);
    long suspended = seller("suspended", false, true);
    long both = seller("both", true, true);
    long lifted = seller("lifted", false, false);
    penalty(lifted, "EXPOSURE_BLOCK", "now() - interval '1 day'");
    jdbc.sql(
            "INSERT INTO seller_solution_integration (seller_user_id, solution_name, status) VALUES (:u, '사방넷', 'CONNECTED')")
        .param("u", active)
        .update();

    assertThat(ids(SellerStatus.SUSPENDED))
        .contains(suspended, both)
        .doesNotContain(restricted, active, lifted);
    assertThat(ids(SellerStatus.RESTRICTED))
        .contains(restricted)
        .doesNotContain(both, suspended, active, lifted);
    assertThat(ids(SellerStatus.ACTIVE))
        .contains(active, lifted)
        .doesNotContain(restricted, suspended, both);

    SellerCounts after = repo.counts();
    assertThat(after.restricted() - before.restricted()).isEqualTo(1);
    assertThat(after.suspended() - before.suspended()).isEqualTo(2);
    assertThat(after.active() - before.active()).isEqualTo(2);

    SellerRepository.SellerListRow row =
        repo.pageSellerList(0, 10_000, null).stream()
            .filter(r -> r.profile().userId() == active)
            .findFirst()
            .orElseThrow();
    assertThat(row.profile().userId()).isEqualTo(active);
    assertThat(row.solutionName()).isEqualTo("사방넷");
  }

  @Test
  void expiredSuspensionAndLiftedSanctionDoNotCount() {
    long seller = seller("expired", false, false);
    jdbc.sql(
            """
            INSERT INTO trust_sanction (id, subject_type, subject_user_id, kind, reason, status, starts_at, expires_at, created_by)
            VALUES (:id, 'USER', :u, 'SELLING_SUSPENSION', 'past', 'ACTIVE', now() - interval '2 days', now() - interval '1 hour', :a)
            """)
        .param("id", UUID.randomUUID())
        .param("u", seller)
        .param("a", admin)
        .update();
    jdbc.sql(
            """
            INSERT INTO trust_sanction (id, subject_type, subject_user_id, kind, reason, status, created_by, lifted_by, lifted_at)
            VALUES (:id, 'USER', :u, 'ACCOUNT_SUSPENSION', 'lifted', 'LIFTED', :a, :a, now())
            """)
        .param("id", UUID.randomUUID())
        .param("u", seller)
        .param("a", admin)
        .update();

    assertThat(ids(SellerStatus.SUSPENDED)).doesNotContain(seller);
    assertThat(ids(SellerStatus.ACTIVE)).contains(seller);
  }

  private static Set<Long> ids(SellerStatus status) {
    List<SellerRepository.SellerListRow> rows = repo.pageSellerList(0, 10_000, status);
    return rows.stream().map(r -> r.profile().userId()).collect(Collectors.toSet());
  }

  private static long seller(String tag, boolean restricted, boolean suspended) {
    long user = newUser();
    jdbc.sql("INSERT INTO seller_profiles (user_id, shop_name) VALUES (:u, :s)")
        .param("u", user)
        .param("s", "shop-" + tag + "-" + SEQ.incrementAndGet() + "-" + user)
        .update();
    if (restricted) {
      penalty(user, "EXPOSURE_BLOCK", "now() + interval '14 days'");
    }
    if (suspended) {
      jdbc.sql(
              """
              INSERT INTO trust_sanction (id, subject_type, subject_user_id, kind, reason, created_by)
              VALUES (:id, 'USER', :u, 'SELLING_SUSPENSION', 'test', :a)
              """)
          .param("id", UUID.randomUUID())
          .param("u", user)
          .param("a", admin)
          .update();
    }
    return user;
  }

  private static void penalty(long seller, String kind, String expiresSql) {
    jdbc.sql(
            "INSERT INTO seller_penalty (seller_user_id, kind, expires_at) VALUES (:u, :k, "
                + expiresSql
                + ")")
        .param("u", seller)
        .param("k", kind)
        .update();
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (public_id) VALUES (gen_random_uuid()) RETURNING id")
        .query(Long.class)
        .single();
  }
}
