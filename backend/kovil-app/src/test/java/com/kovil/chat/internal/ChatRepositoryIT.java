package com.kovil.chat.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.chat.api.ChatDtos.MessageView;
import com.kovil.chat.api.ChatDtos.ThreadView;
import com.kovil.shared.id.Ids;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Covers the viewer-specific last message, unread count and translated copies.
 */
class ChatRepositoryIT extends PostgresIntegrationTest {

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
  void listShowsViewerLanguageLastMessageAndUnread() {
    long buyer = seedUser();
    long seller = seedUser();
    UUID thread = repository.openThread(Ids.newUuidV7(), buyer, seller, null, null).threadId();
    repository.insertMessage(Ids.newUuidV7(), thread, buyer, "Is it restocked?", "재입고 되었나요?");
    repository.insertMessage(Ids.newUuidV7(), thread, seller, "재입고 됐어요", "It is restocked");

    ThreadView asBuyer = repository.findView(thread, buyer).orElseThrow();
    ThreadView asSeller = repository.findView(thread, seller).orElseThrow();

    assertThat(asBuyer.lastMessage()).isEqualTo("It is restocked");
    assertThat(asBuyer.unreadCount()).isEqualTo(1);
    assertThat(asBuyer.product()).isNull();
    assertThat(asSeller.lastMessage()).isEqualTo("재입고 됐어요");
    assertThat(asSeller.unreadCount()).isEqualTo(1);
    assertThat(repository.listThreads(buyer, 10))
        .extracting(ThreadView::id)
        .containsExactly(thread);
  }

  @Test
  void messagesCarryTranslatedCopyOrNull() {
    long buyer = seedUser();
    long seller = seedUser();
    UUID thread = repository.openThread(Ids.newUuidV7(), buyer, seller, null, null).threadId();
    repository.insertMessage(Ids.newUuidV7(), thread, buyer, "Hello", "안녕하세요");
    repository.insertMessage(Ids.newUuidV7(), thread, seller, "Hi", null);

    List<MessageView> messages = repository.listMessages(thread, 10);

    assertThat(messages).extracting(MessageView::translatedBody).containsExactly("안녕하세요", null);
  }

  @Test
  void reopeningThreadKeepsSingleRowPerPair() {
    long buyer = seedUser();
    long seller = seedUser();
    ChatRepository.OpenResult first =
        repository.openThread(Ids.newUuidV7(), buyer, seller, null, null);
    ChatRepository.OpenResult again =
        repository.openThread(Ids.newUuidV7(), buyer, seller, null, null);

    assertThat(first.inserted()).isTrue();
    assertThat(again.inserted()).isFalse();
    assertThat(again.threadId()).isEqualTo(first.threadId());
  }

  private static long seedUser() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+82" + UUID.randomUUID().toString().replace("-", "").substring(0, 9))
        .query(Long.class)
        .single();
  }
}
