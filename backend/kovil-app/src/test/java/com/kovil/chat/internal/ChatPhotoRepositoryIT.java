package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Photo rows, the five-photo cap and the thread preview query run against real
 * SQL.
 */
class ChatPhotoRepositoryIT extends PostgresIntegrationTest {

  private static ChatRepository repository;
  private static JdbcClient jdbc;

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
    repository = new ChatRepository(jdbc);
  }

  @Test
  void photosKeepTheirOrderAndPhotoOnlyMessagesAreStored() {
    long buyer = seedUser();
    long seller = seedUser();
    UUID thread = seedThread(buyer, seller);
    UUID message = UUID.randomUUID();
    List<UUID> media = List.of(seedMedia(buyer), seedMedia(buyer));

    repository.insertMessage(message, thread, buyer, "", false);
    repository.insertPhotos(message, media);

    assertThat(repository.photoIds(List.of(message))).isEqualTo(Map.of(message, media));
    assertThat(repository.listMessages(thread, 10))
        .singleElement()
        .satisfies(m -> assertThat(m.body()).isEmpty());
  }

  @Test
  void threadPreviewCarriesCounterpartNameAndNewestMessage() {
    long buyer = seedUser();
    long seller = seedUser();
    UUID thread = seedThread(buyer, seller);
    repository.insertMessage(UUID.randomUUID(), thread, buyer, "older", false);
    repository.insertMessage(UUID.randomUUID(), thread, seller, "newest", false);

    var view = repository.findView(thread, buyer).orElseThrow();

    assertThat(view.lastMessage()).isEqualTo("newest");
    assertThat(view.lastMessageSenderId()).isEqualTo(seller);
    assertThat(view.unreadCount()).isEqualTo(1);
    assertThat(view.delayedAt()).isNull();
  }

  private static UUID seedThread(long buyer, long seller) {
    UUID id = UUID.randomUUID();
    jdbc.sql("INSERT INTO chat_thread (id, buyer_id, seller_id) VALUES (:id, :b, :s)")
        .param("id", id)
        .param("b", buyer)
        .param("s", seller)
        .update();
    return id;
  }

  private static UUID seedMedia(long owner) {
    UUID id = UUID.randomUUID();
    jdbc.sql(
            """
            INSERT INTO media_asset (id, owner_id, purpose, content_type, declared_bytes, status, moderation_status)
            VALUES (:id, :owner, 'CHAT', 'image/jpeg', 1000, 'READY', 'APPROVED')
            """)
        .param("id", id)
        .param("owner", owner)
        .update();
    return id;
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+82" + UUID.randomUUID().toString().replace("-", "").substring(0, 9))
        .query(Long.class)
        .single();
  }
}
