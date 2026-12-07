package com.kovil.review.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.review.api.ReviewDtos.FitFeedback;
import com.kovil.review.api.ReviewDtos.ReviewRequest;
import com.kovil.review.api.ReviewDtos.ReviewStatus;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Schema and SQL rules from V18/V19 . */
class ReviewRepositoryTest extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static ReviewRepository reviews;
  private static ReviewStatsRepository stats;
  private static ReviewEngagementRepository engagement;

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
    reviews = new ReviewRepository(jdbc);
    stats = new ReviewStatsRepository(jdbc);
    engagement = new ReviewEngagementRepository(jdbc);
  }

  @Test
  void aggregatesFollowCreateHideAndDeleteExactly() {
    long product = newProduct();
    long user = newUser();
    long id = insert(product, user, UUID.randomUUID(), 4).orElseThrow();
    stats.move(
        product,
        ReviewStats.NONE,
        ReviewStats.contribution(ReviewStatus.PUBLISHED, 4, FitFeedback.TRUE_TO_SIZE));

    ReviewRow row = reviews.findById(id).orElseThrow();
    stats.move(
        product,
        ReviewStats.of(row),
        ReviewStats.contribution(ReviewStatus.HIDDEN, 4, FitFeedback.TRUE_TO_SIZE));
    assertThat(stats.find(product)).isEqualTo(ReviewStats.NONE);

    reviews.delete(id);
    assertThat(stats.find(product).count()).isZero();
  }

  @Test
  void secondReviewOfSameProductBySameUserIsRejectedByDatabase() {
    long product = newProduct();
    long user = newUser();
    insert(product, user, UUID.randomUUID(), 5);

    assertThat(insert(product, user, UUID.randomUUID(), 1)).isEmpty();
  }

  @Test
  void helpfulVoteIsOncePerUser() {
    long product = newProduct();
    long author = newUser();
    long voter = newUser();
    long id = insert(product, author, UUID.randomUUID(), 5).orElseThrow();

    assertThat(engagement.insertVote(id, voter)).isTrue();
    assertThat(engagement.insertVote(id, voter)).isFalse();
    assertThat(engagement.deleteVote(id, voter)).isTrue();
    assertThat(engagement.deleteVote(id, voter)).isFalse();
  }

  private Optional<Long> insert(long product, long user, UUID order, int rating) {
    ensureOrder(order, user);
    return reviews.insert(
        UUID.randomUUID(),
        product,
        user,
        order,
        new ReviewRequest(
            rating, FitFeedback.TRUE_TO_SIZE, null, null, false, "t", "b", List.of()));
  }

  /** Review rows reference orders; a bare order row is enough for these tests. */
  private void ensureOrder(UUID order, long buyer) {
    jdbc.sql(
            "INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, total_krw,"
                + " reservation_expires_at) VALUES (:id, :no, :buyer, :addr, 'DELIVERED', 1000,"
                + " 1000, now()) ON CONFLICT (id) DO NOTHING")
        .param("id", order)
        .param("no", "KV-T-" + order)
        .param("buyer", buyer)
        .param("addr", UUID.randomUUID())
        .update();
  }

  private static long newProduct() {
    return newProduct(UUID.randomUUID(), newUser());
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

  private static long newVariant(long product) {
    return jdbc.sql(
            "INSERT INTO product_variant (public_id, product_id, size, color, stock)"
                + " VALUES (:pid, :product, 'M', 'Black', 5) RETURNING id")
        .param("pid", UUID.randomUUID())
        .param("product", product)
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
