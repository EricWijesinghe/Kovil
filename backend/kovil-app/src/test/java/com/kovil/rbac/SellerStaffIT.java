package com.kovil.rbac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.error.ProblemException;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.concurrent.atomic.AtomicLong;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Staff invite, re-role and remove against real seller_profiles and users rows.
 */
class SellerStaffIT extends PostgresIntegrationTest {

  private static final AtomicLong SEQ = new AtomicLong();

  private static JdbcClient jdbc;
  private static SellerAccess access;
  private static SellerStaffService staff;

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
    SellerStaffRepository repo = new SellerStaffRepository(jdbc);
    access = new SellerAccess(repo);
    staff = new SellerStaffService(repo, access);
  }

  @Test
  void ownerInvitesReRolesAndRemovesStaff() {
    long owner = approvedSeller();
    TestUser member = newUser();

    var id = staff.invite(owner, member.phone(), SellerStaffRole.PRODUCTS);
    assertThat(staff.list(owner)).hasSize(1);
    assertThat(access.resolve(member.id()).orElseThrow().permissions())
        .containsExactly("seller:products:write");

    staff.changeRole(owner, id, SellerStaffRole.ORDERS_CS);
    assertThat(access.resolve(member.id()).orElseThrow().permissions())
        .containsExactlyInAnyOrder("seller:orders:write", "seller:cs:write");

    staff.remove(owner, id);
    assertThat(access.resolve(member.id())).isEmpty();
  }

  @Test
  void nonRepresentativeStaffCannotManageStaff() {
    long owner = approvedSeller();
    TestUser productsStaff = newUser();
    staff.invite(owner, productsStaff.phone(), SellerStaffRole.PRODUCTS);

    assertThatThrownBy(
            () -> staff.invite(productsStaff.id(), newUser().phone(), SellerStaffRole.PRODUCTS))
        .isInstanceOf(ProblemException.class);
    assertThatThrownBy(() -> staff.list(productsStaff.id())).isInstanceOf(ProblemException.class);
  }

  @Test
  void rejectsNonE164AndDuplicateMembership() {
    long owner = approvedSeller();
    TestUser member = newUser();

    assertThatThrownBy(() -> staff.invite(owner, "010-1234", SellerStaffRole.PRODUCTS))
        .isInstanceOf(ProblemException.class);

    staff.invite(owner, member.phone(), SellerStaffRole.PRODUCTS);
    assertThatThrownBy(() -> staff.invite(owner, member.phone(), SellerStaffRole.ORDERS_CS))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void pendingSellerHasNoStaffRights() {
    long pending = newUser().id();
    jdbc.sql("INSERT INTO seller_profiles (user_id, shop_name, status) VALUES (:u, :s, 'PENDING')")
        .param("u", pending)
        .param("s", "shop-" + SEQ.incrementAndGet())
        .update();

    assertThat(access.resolve(pending)).isEmpty();
  }

  @Test
  void suspendedSellersStaffLoseAccess() {
    long owner = approvedSeller();
    TestUser member = newUser();
    staff.invite(owner, member.phone(), SellerStaffRole.ORDERS_CS);
    assertThat(access.resolve(member.id())).isPresent();

    jdbc.sql(
            "INSERT INTO trust_sanction (id, subject_type, subject_user_id, kind, reason, created_by)"
                + " VALUES (gen_random_uuid(), 'USER', :u, 'SELLING_SUSPENSION', 'test', :u)")
        .param("u", owner)
        .update();

    assertThat(access.resolve(member.id())).isEmpty();
    assertThatThrownBy(() -> access.requireSeller(member.id(), "seller:orders:write"))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void withdrawnSellersStaffLoseAccess() {
    long owner = approvedSeller();
    TestUser member = newUser();
    staff.invite(owner, member.phone(), SellerStaffRole.PRODUCTS);

    jdbc.sql(
            "INSERT INTO seller_withdrawal (id, seller_id, status)"
                + " VALUES (gen_random_uuid(), :u, 'COMPLETED')")
        .param("u", owner)
        .update();

    assertThat(access.resolve(member.id())).isEmpty();
  }

  @Test
  void suspendedOwnerAccountOrProfileRemovesStaffAccess() {
    long owner = approvedSeller();
    TestUser member = newUser();
    staff.invite(owner, member.phone(), SellerStaffRole.PRODUCTS);

    jdbc.sql("UPDATE seller_profiles SET status = 'SUSPENDED' WHERE user_id = :u")
        .param("u", owner)
        .update();
    assertThat(access.resolve(member.id())).isEmpty();

    jdbc.sql("UPDATE seller_profiles SET status = 'APPROVED' WHERE user_id = :u")
        .param("u", owner)
        .update();
    jdbc.sql("UPDATE users SET status = 'SUSPENDED' WHERE id = :u").param("u", owner).update();
    assertThat(access.resolve(member.id())).isEmpty();
  }

  private static long approvedSeller() {
    long user = newUser().id();
    jdbc.sql("INSERT INTO seller_profiles (user_id, shop_name, status) VALUES (:u, :s, 'APPROVED')")
        .param("u", user)
        .param("s", "shop-" + SEQ.incrementAndGet())
        .update();
    return user;
  }

  private record TestUser(long id, String phone) {}

  private static TestUser newUser() {
    String phone = String.format("+82108%08d", SEQ.incrementAndGet());
    long id =
        jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
            .param("p", phone)
            .query(Long.class)
            .single();
    return new TestUser(id, phone);
  }
}
