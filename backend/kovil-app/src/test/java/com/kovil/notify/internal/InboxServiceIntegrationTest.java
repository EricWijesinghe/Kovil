package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.notify.api.InboxDtos.Page;
import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.InboxPost;
import com.kovil.shared.error.ProblemException;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.Optional;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Consent gating, paging, read state and ownership on notify_inbox. */
class InboxServiceIntegrationTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static InboxService inbox;
  private static ConsentRegistry consents;

  @BeforeAll
  static void migrateAndWire() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    consents = new ConsentRegistry(jdbc);
    inbox =
        new InboxService(
            new InboxRepository(jdbc),
            consents,
            (publicId) -> Optional.empty(),
            new KindPreferenceService(new KindPreferenceRepository(jdbc)));
  }

  private long newUser() {
    return jdbc.sql(
            "INSERT INTO users (phone, public_id) VALUES (:phone, gen_random_uuid()) RETURNING id")
        .param("phone", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }

  private void post(long user, InboxKind kind, String title) {
    inbox.post(new InboxPost(user, kind, title, "", "/orders"));
  }

  @Test
  void marketingWithoutConsentIsSuppressedButServiceIsKept() {
    long user = newUser();

    assertThat(inbox.post(new InboxPost(user, InboxKind.DEAL, "sale", "", "/"))).isFalse();
    assertThat(inbox.post(new InboxPost(user, InboxKind.ORDER, "order", "", "/orders"))).isTrue();

    assertThat(inbox.unreadCount(user)).isEqualTo(1);
  }

  @Test
  void marketingPostedAfterConsent() {
    long user = newUser();
    consents.setMarketing(user, true, "2026-12", "APP");

    assertThat(inbox.post(new InboxPost(user, InboxKind.FOLLOWED_SHOP, "new", "", "/"))).isTrue();
  }

  @Test
  void pagingReturnsNewestFirstWithCursor() {
    long user = newUser();
    for (int i = 0; i < 3; i++) {
      post(user, InboxKind.QNA_ANSWER, "q" + i);
    }

    Page first = inbox.page(user, null, 2);
    assertThat(first.items()).hasSize(2);
    assertThat(first.nextCursor()).isNotNull();
    Page second = inbox.page(user, first.nextCursor(), 2);
    assertThat(second.items()).hasSize(1);
    assertThat(second.nextCursor()).isNull();
    assertThat(second.unreadCount()).isEqualTo(3);
  }

  @Test
  void markReadIsOwnerScopedAndIdempotent() {
    long owner = newUser();
    long other = newUser();
    post(owner, InboxKind.ORDER, "mine");
    UUID id = inbox.page(owner, null, 1).items().get(0).id();

    assertThatThrownBy(() -> inbox.markRead(other, id)).isInstanceOf(ProblemException.class);
    inbox.markRead(owner, id);
    inbox.markRead(owner, id);

    assertThat(inbox.unreadCount(owner)).isZero();
    assertThat(inbox.markAllRead(owner)).isZero();
  }

  @Test
  void markAllReadClearsEveryUnreadItem() {
    long user = newUser();
    post(user, InboxKind.ORDER, "a");
    post(user, InboxKind.ORDER, "b");

    assertThat(inbox.markAllRead(user)).isEqualTo(2);
    assertThat(inbox.unreadCount(user)).isZero();
  }
}
