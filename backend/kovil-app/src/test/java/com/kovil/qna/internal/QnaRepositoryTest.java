package com.kovil.qna.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.qna.api.QnaDtos.QuestionStatus;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Schema and SQL rules from V48: answer pairing, hidden filtering, seller scoping, paging. */
class QnaRepositoryTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static QnaRepository repository;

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
    repository = new QnaRepository(jdbc);
  }

  @Test
  void hiddenQuestionsLeaveFeedAndSellerInboxButStayInMyList() {
    long seller = newUser();
    long asker = newUser();
    UUID product = UUID.randomUUID();
    long productId = newProduct(product, seller);
    long question = repository.insert(UUID.randomUUID(), productId, asker, false, "Size?");

    assertThat(repository.listPublic(productId, Long.MAX_VALUE, 10)).hasSize(1);
    repository.setVisibility(question, true, "spam");

    assertThat(repository.listPublic(productId, Long.MAX_VALUE, 10)).isEmpty();
    assertThat(repository.listForSeller(seller, false, Long.MAX_VALUE, 10)).isEmpty();
    assertThat(repository.listByAsker(asker, Long.MAX_VALUE, 10))
        .singleElement()
        .extracting(QnaRow::status)
        .isEqualTo(QuestionStatus.HIDDEN);
  }

  @Test
  void answerThenRestoreKeepsAnsweredStatusAndUnansweredFilterWorks() {
    long seller = newUser();
    long asker = newUser();
    long productId = newProduct(UUID.randomUUID(), seller);
    long answered = repository.insert(UUID.randomUUID(), productId, asker, true, "Q1");
    repository.insert(UUID.randomUUID(), productId, asker, false, "Q2");

    repository.setAnswer(answered, seller, "A1");
    repository.setVisibility(answered, true, null);
    repository.setVisibility(answered, false, null);

    assertThat(repository.listForSeller(seller, true, Long.MAX_VALUE, 10))
        .singleElement()
        .extracting(QnaRow::body)
        .isEqualTo("Q2");
    assertThat(repository.listForSeller(seller, false, Long.MAX_VALUE, 10)).hasSize(2);
  }

  @Test
  void publicFeedPagesNewestFirstByCursor() {
    long seller = newUser();
    long asker = newUser();
    long productId = newProduct(UUID.randomUUID(), seller);
    for (int i = 0; i < 3; i++) {
      repository.insert(UUID.randomUUID(), productId, asker, false, "Q" + i);
    }

    var firstPage = repository.listPublic(productId, Long.MAX_VALUE, 2);
    var secondPage = repository.listPublic(productId, firstPage.get(1).id(), 2);

    assertThat(firstPage).hasSize(2);
    assertThat(secondPage).singleElement().extracting(QnaRow::body).isEqualTo("Q0");
  }

  private static long newProduct(UUID publicId, long seller) {
    long category =
        jdbc.sql("INSERT INTO categories (slug) VALUES (:slug) RETURNING id")
            .param("slug", "c-" + UUID.randomUUID())
            .query(Long.class)
            .single();
    return jdbc.sql(
            "INSERT INTO products (public_id, seller_id, category_id, status, title, price_krw)"
                + " VALUES (:pid, :seller, :cat, 'LIVE', 'Tee', 1000) RETURNING id")
        .param("pid", publicId)
        .param("seller", seller)
        .param("cat", category)
        .query(Long.class)
        .single();
  }

  private static long newUser() {
    long digits = ThreadLocalRandom.current().nextLong(10_000_000L, 99_999_999L);
    return jdbc.sql("INSERT INTO users (phone, public_id) VALUES (:phone, :pid) RETURNING id")
        .param("phone", "+8210" + digits)
        .param("pid", UUID.randomUUID())
        .query(Long.class)
        .single();
  }
}
