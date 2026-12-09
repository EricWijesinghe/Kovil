package com.kovil.support.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.shared.id.Ids;
import com.kovil.support.api.SupportAuthorSide;
import com.kovil.support.api.SupportCategory;
import com.kovil.support.api.SupportSource;
import com.kovil.support.api.SupportStatus;
import com.kovil.support.internal.SupportRows.TicketRow;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Schema and SQL rules from V52: ownership, queue filters, attachment ordering. */
class SupportRepositoryIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2027-03-01T03:00:00Z");

  private static JdbcClient jdbc;
  private static SupportRepository repo;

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
    repo = new SupportRepository(jdbc);
  }

  @Test
  void ticketIsVisibleOnlyToItsRequester() {
    long owner = newUser();
    UUID id = open(owner, SupportSource.GENERAL, null, null);

    assertThat(repo.findForRequester(id, owner)).isPresent();
    assertThat(repo.findForRequester(id, newUser())).isEmpty();
    assertThat(repo.listForRequester(owner, 10)).extracting(TicketRow::id).containsExactly(id);
  }

  @Test
  void orderTicketNeedsAnOrderTheBuyerOwns() {
    long buyer = newUser();
    UUID order = newOrder(buyer);

    assertThat(repo.ownedOrderStatus(buyer, order)).isPresent();
    assertThat(repo.ownedOrderStatus(newUser(), order)).isEmpty();
  }

  @Test
  void productIsResolvedFromPublicId() {
    UUID publicId = UUID.randomUUID();
    long product = newProduct(publicId);

    assertThat(repo.productIdByPublicId(publicId)).contains(product);
    assertThat(repo.productIdByPublicId(UUID.randomUUID())).isEmpty();
  }

  @Test
  void messagesKeepOrderAndAttachmentKeys() {
    long owner = newUser();
    UUID id = open(owner, SupportSource.GENERAL, null, null);
    String key = "support/" + owner + "/" + UUID.randomUUID() + ".jpg";

    repo.insertMessage(id, owner, SupportAuthorSide.CUSTOMER, "photo", List.of(key), NOW);
    repo.insertMessage(id, owner, SupportAuthorSide.STAFF, "ok", List.of(), NOW.plusSeconds(5));

    assertThat(repo.messages(id))
        .extracting(m -> m.authorSide())
        .containsExactly(SupportAuthorSide.CUSTOMER, SupportAuthorSide.STAFF);
    assertThat(repo.attachments(id)).extracting(a -> a.objectKey()).containsExactly(key);
  }

  @Test
  void queueFiltersByStatusAndAssignee() {
    long staff = newUser();
    UUID mine = open(newUser(), SupportSource.GENERAL, null, null);
    UUID other = open(newUser(), SupportSource.GENERAL, null, null);
    repo.updateAssignee(mine, staff, NOW);
    repo.updateState(other, SupportStatus.CLOSED, NOW, NOW, NOW);

    assertThat(repo.queue(null, staff, 50)).extracting(TicketRow::id).containsExactly(mine);
    assertThat(repo.queue(SupportStatus.CLOSED, null, 50))
        .extracting(TicketRow::id)
        .contains(other);
    assertThat(repo.find(mine)).map(TicketRow::assigneeId).contains(staff);
  }

  private static UUID open(long requester, SupportSource source, UUID order, Long product) {
    UUID id = Ids.newUuidV7();
    repo.insertTicket(
        id,
        requester,
        source,
        SupportCategory.OTHER,
        "Help",
        order,
        product,
        NOW.plusSeconds(3600),
        NOW.plusSeconds(7200),
        NOW);
    return id;
  }

  private static long newUser() {
    long digits = ThreadLocalRandom.current().nextLong(10_000_000L, 99_999_999L);
    return jdbc.sql("INSERT INTO users (phone, public_id) VALUES (:phone, :pid) RETURNING id")
        .param("phone", "+8210" + digits)
        .param("pid", UUID.randomUUID())
        .query(Long.class)
        .single();
  }

  private static UUID newOrder(long buyer) {
    UUID order = UUID.randomUUID();
    jdbc.sql(
            "INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, total_krw,"
                + " reservation_expires_at) VALUES (:id, :no, :buyer, :addr, 'DELIVERED', 1000,"
                + " 1000, now())")
        .param("id", order)
        .param("no", "KV-S-" + order)
        .param("buyer", buyer)
        .param("addr", UUID.randomUUID())
        .update();
    return order;
  }

  private static long newProduct(UUID publicId) {
    long category =
        jdbc.sql("INSERT INTO categories (slug) VALUES (:slug) RETURNING id")
            .param("slug", "c-" + UUID.randomUUID())
            .query(Long.class)
            .single();
    return jdbc.sql(
            "INSERT INTO products (public_id, seller_id, category_id, status, title, price_krw)"
                + " VALUES (:pid, :seller, :cat, 'LIVE', 'Tee', 1000) RETURNING id")
        .param("pid", publicId)
        .param("seller", newUser())
        .param("cat", category)
        .query(Long.class)
        .single();
  }
}
