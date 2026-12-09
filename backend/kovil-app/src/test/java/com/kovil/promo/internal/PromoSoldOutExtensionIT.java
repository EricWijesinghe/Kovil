package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.kovil.promo.api.PromoApi.Line;
import com.kovil.shared.id.Ids;
import com.kovil.system.SettingsService;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Sold-out releases restore a committed coupon and push its end date out by the grace period. */
class PromoSoldOutExtensionIT extends PostgresIntegrationTest {

  private static final long SELLER = 901L;
  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");
  private static final Instant ENDS = NOW.plus(Duration.ofHours(1));
  private static final List<Line> LINES = List.of(new Line(SELLER, 20_000L));

  private static JdbcClient jdbc;
  private static PromoRepository repo;
  private static PromoService promo;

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
    repo = new PromoRepository(jdbc);
    promo =
        new PromoService(
            repo,
            mock(ApplicationEventPublisher.class),
            Clock.fixed(NOW, ZoneOffset.UTC),
            mock(SettingsService.class));
  }

  @Test
  void soldOutReleaseExtendsRestoredCouponBySevenDays() {
    UUID coupon = coupon();
    long buyer = user();
    repo.insertWallet(coupon, buyer);
    UUID order = Ids.newUuidV7();
    promo.reserve(order, buyer, List.of(coupon), LINES);
    promo.commit(order);

    promo.releaseForSoldOut(order);

    assertThat(redeemed(coupon)).isZero();
    assertThat(endsAt(coupon)).isEqualTo(ENDS.plus(Duration.ofDays(7)));
  }

  @Test
  void ordinaryCancelRestoresWithoutExtending() {
    UUID coupon = coupon();
    long buyer = user();
    repo.insertWallet(coupon, buyer);
    UUID order = Ids.newUuidV7();
    promo.reserve(order, buyer, List.of(coupon), LINES);
    promo.commit(order);

    promo.release(order);

    assertThat(redeemed(coupon)).isZero();
    assertThat(endsAt(coupon)).isEqualTo(ENDS);
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }

  private static UUID coupon() {
    UUID id = Ids.newUuidV7();
    CouponSpec spec =
        new CouponSpec(
            "c",
            "PLATFORM",
            null,
            "FIXED",
            3_000L,
            null,
            null,
            0L,
            NOW.minusSeconds(3600),
            ENDS,
            1,
            5,
            "CLAIM",
            List.of(),
            false);
    repo.insertCoupon(id, CouponCodes.hash(id.toString()), spec, NOW);
    return id;
  }

  private static int redeemed(UUID coupon) {
    return jdbc.sql("SELECT redeemed_count FROM promo_coupon WHERE id = :id")
        .param("id", coupon)
        .query(Integer.class)
        .single();
  }

  private static Instant endsAt(UUID coupon) {
    return jdbc.sql("SELECT ends_at FROM promo_coupon WHERE id = :id")
        .param("id", coupon)
        .query((rs, n) -> rs.getTimestamp("ends_at").toInstant())
        .single();
  }
}
