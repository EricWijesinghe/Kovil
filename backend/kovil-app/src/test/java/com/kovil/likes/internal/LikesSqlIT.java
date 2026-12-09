package com.kovil.likes.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.likes.api.LikesDtos.FeedItem;
import com.kovil.likes.api.LikesDtos.LikeState;
import com.kovil.likes.api.LikesDtos.LikedProduct;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.CursorPage;
import com.kovil.testing.PostgresIntegrationTest;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Counters, wishlist and follow feed under real SQL. Needs Docker for Testcontainers. */
class LikesSqlIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static LikeService likes;
  private static FollowService follows;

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
    RateLimiter open = Mockito.mock(RateLimiter.class);
    jdbc.sql(
            "INSERT INTO categories (slug, names) VALUES ('it-cat', '{}') ON CONFLICT (slug) DO NOTHING")
        .update();
    likes = new LikeService(new LikeRepository(jdbc), open);
    follows = new FollowService(new FollowRepository(jdbc), open);
  }

  @Test
  void likeAndUnlikeKeepProductCounterExact() {
    long seller = user();
    UUID product = liveProduct(seller, 10_000L);
    long buyer = user();

    likes.like(buyer, product);
    likes.like(buyer, product);
    assertThat(likeCount(product)).isEqualTo(1L);

    likes.unlike(buyer, product);
    likes.unlike(buyer, product);
    assertThat(likeCount(product)).isZero();
  }

  @Test
  void likeStateReportsLikedAndCount() {
    long seller = user();
    UUID product = liveProduct(seller, 12_000L);
    long buyer = user();

    likes.like(buyer, product);

    LikeState state = likes.state(buyer, product);
    assertThat(state.liked()).isTrue();
    assertThat(state.likeCount()).isEqualTo(1L);
  }

  @Test
  void wishlistListsNewestFirstWithCursor() {
    long seller = user();
    UUID first = liveProduct(seller, 1_000L);
    UUID second = liveProduct(seller, 2_000L);
    long buyer = user();
    likes.like(buyer, first);
    likes.like(buyer, second);

    CursorPage<LikedProduct> page = likes.list(buyer, null, 1);

    assertThat(page.items()).extracting(LikedProduct::productId).containsExactly(second);
    assertThat(page.nextCursor()).isNotNull();
  }

  @Test
  void wishlistCountAndSoldOutFlagFollowStock() {
    long seller = user();
    UUID inStock = liveProduct(seller, 3_000L);
    UUID soldOut = liveProduct(seller, 4_000L);
    variant(inStock, 5);
    variant(soldOut, 0);
    long buyer = user();
    likes.like(buyer, inStock);
    likes.like(buyer, soldOut);

    assertThat(likes.count(buyer).count()).isEqualTo(2L);
    CursorPage<LikedProduct> page = likes.list(buyer, null, 10);
    assertThat(page.items())
        .filteredOn(i -> i.productId().equals(soldOut))
        .extracting(LikedProduct::soldOut)
        .containsExactly(true);
    assertThat(page.items())
        .filteredOn(i -> i.productId().equals(inStock))
        .extracting(LikedProduct::soldOut)
        .containsExactly(false);
  }

  @Test
  void followCounterAndFeedOnlyShowLiveProductsOfFollowedShops() {
    long seller = user();
    shop(seller);
    UUID live = liveProduct(seller, 5_000L);
    UUID hidden = product(seller, "DRAFT", 6_000L);
    long buyer = user();

    follows.follow(buyer, shopPublicId(seller));

    assertThat(followerCount(seller)).isEqualTo(1L);
    CursorPage<FeedItem> feed = follows.feed(buyer, null, 20);
    assertThat(feed.items()).extracting(FeedItem::productId).containsExactly(live);
    assertThat(feed.items()).noneMatch(i -> i.productId().equals(hidden));
  }

  @Test
  void sellerRowCannotFollowItself() {
    long seller = user();
    shop(seller);

    assertThatThrownBy(
            () ->
                jdbc.sql("INSERT INTO shop_follow (follower_id, seller_id) VALUES (:u, :u)")
                    .param("u", seller)
                    .update())
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private long user() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime())
        .query(Long.class)
        .single();
  }

  private void shop(long sellerId) {
    jdbc.sql(
            "INSERT INTO seller_profiles (user_id, shop_name, status, public_id)"
                + " VALUES (:u, :n, 'APPROVED', :pid)")
        .param("u", sellerId)
        .param("n", "shop-" + sellerId)
        .param("pid", Ids.newUuidV7())
        .update();
  }

  private UUID shopPublicId(long sellerId) {
    return jdbc.sql("SELECT public_id FROM seller_profiles WHERE user_id = :u")
        .param("u", sellerId)
        .query(UUID.class)
        .single();
  }

  private void variant(UUID product, int stock) {
    jdbc.sql(
            "INSERT INTO product_variant (product_id, size, color, stock)"
                + " SELECT id, 'M', 'Black', :stock FROM products WHERE public_id = :pid")
        .param("pid", product)
        .param("stock", stock)
        .update();
  }

  private UUID liveProduct(long sellerId, long price) {
    return product(sellerId, "LIVE", price);
  }

  private UUID product(long sellerId, String status, long price) {
    UUID pid = Ids.newUuidV7();
    jdbc.sql(
            "INSERT INTO products (public_id, seller_id, category_id, status, title, price_krw)"
                + " VALUES (:pid, :s, (SELECT id FROM categories ORDER BY id LIMIT 1), :st, 'item', :p)")
        .param("pid", pid)
        .param("s", sellerId)
        .param("st", status)
        .param("p", price)
        .update();
    return pid;
  }

  private long likeCount(UUID product) {
    return jdbc.sql("SELECT like_count FROM products WHERE public_id = :pid")
        .param("pid", product)
        .query(Long.class)
        .single();
  }

  private long followerCount(long sellerId) {
    return jdbc.sql("SELECT follower_count FROM seller_profiles WHERE user_id = :u")
        .param("u", sellerId)
        .query(Long.class)
        .single();
  }
}
