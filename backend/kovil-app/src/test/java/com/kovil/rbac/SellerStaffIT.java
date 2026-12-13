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
    assertThat(staff.list(owner).get(0).accepted()).isFalse();
    assertThat(access.resolve(member.id())).isEmpty();

    staff.acceptInvitation(member.id());
    assertThat(staff.list(owner).get(0).accepted()).isTrue();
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
    staff.acceptInvitation(productsStaff.id());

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
  void invitationIsVisibleToInviteeAndDeclineRemovesIt() {
    long owner = approvedSeller();
    TestUser invitee = newUser();
    staff.invite(owner, invitee.phone(), SellerStaffRole.ORDERS_CS);

    assertThat(staff.myInvitations(invitee.id())).hasSize(1);
    assertThat(staff.myInvitations(invitee.id()).get(0).role())
        .isEqualTo(SellerStaffRole.ORDERS_CS);

    staff.declineInvitation(invitee.id());
    assertThat(staff.myInvitations(invitee.id())).isEmpty();
    assertThat(staff.list(owner)).isEmpty();
    assertThatThrownBy(() -> staff.acceptInvitation(invitee.id()))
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
