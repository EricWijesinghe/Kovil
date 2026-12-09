package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Block and kind filters under real SQL. Needs Docker for Testcontainers. */
class CommunityRepositorySqlIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static CommunityRepository repo;

  @BeforeAll
  static void setUp() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    repo = new CommunityRepository(jdbc);
  }

  @Test
  void blockedAuthorsPostIsNotFoundByDirectLink() {
    long author = user();
    long viewer = user();
    UUID post = UUID.randomUUID();
    repo.insertPost(author, "OOTD", null, "en", "look", null, post);
    jdbc.sql("INSERT INTO community_block (blocker_id, blocked_id) VALUES (:v, :a)")
        .param("v", viewer)
        .param("a", author)
        .update();

    assertThat(repo.findPost(viewer, post)).isEmpty();
    assertThat(repo.findPost(author + 1000, post)).isPresent();
  }

  @Test
  void mineFiltersByKindOrReturnsAllKinds() {
    long author = user();
    repo.insertPost(
        author,
        "OOTD",
        null,
        "en",
        "look",
        "00000000-0000-0000-0000-000000000001",
        UUID.randomUUID());
    repo.insertPost(author, "QUESTION", "SIZE", "en", "size?", null, UUID.randomUUID());

    assertThat(repo.listMine(author, "QUESTION", Long.MAX_VALUE, 10))
        .extracting(CommunityRows.PostRow::kind)
        .containsOnly("QUESTION");
    assertThat(repo.listMine(author, null, Long.MAX_VALUE, 10)).hasSize(2);
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime())
        .query(Long.class)
        .single();
  }
}
