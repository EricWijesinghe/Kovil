package com.kovil.promo.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.kovil.promo.api.PromoApi.Line;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.system.SettingsService;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Clock;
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

/** Quota and per-user limits under real SQL: reserve, release and commit round trips. */
class PromoReservationIT extends PostgresIntegrationTest {

  private static final long SELLER = 900L;
  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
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
  void quotaIsHeldOnReserveAndReturnedOnRelease() {
    UUID coupon = coupon(1);
    long first = user();
    long second = user();
    issue(coupon, first);
    issue(coupon, second);
    UUID order = Ids.newUuidV7();

    assertThat(promo.reserve(order, first, List.of(coupon), LINES)).isEqualTo(3_000L);
    assertThat(redeemed(coupon)).isEqualTo(1);
    assertThatThrownBy(() -> promo.preview(second, List.of(coupon), LINES))
        .isInstanceOf(ApiException.class);

    promo.release(order);
    assertThat(redeemed(coupon)).isZero();
    assertThat(promo.preview(second, List.of(coupon), LINES)).isEqualTo(3_000L);
  }

  @Test
  void commitKeepsRedemptionAndReleaseIsIdempotent() {
    UUID coupon = coupon(5);
    long buyer = user();
    issue(coupon, buyer);
    UUID order = Ids.newUuidV7();
    promo.reserve(order, buyer, List.of(coupon), LINES);

    promo.commit(order);
    promo.release(order);
    promo.release(order);

    assertThat(redeemed(coupon)).isZero();
  }

  @Test
  void committedCouponIsReturnedAfterExpiryWithSevenDayExtension() {
    UUID coupon = coupon(1);
    long buyer = user();
    issue(coupon, buyer);
    UUID order = Ids.newUuidV7();
    promo.reserve(order, buyer, List.of(coupon), LINES);
    promo.commit(order);
    Instant later = NOW.plusSeconds(2 * 24 * 3600L); // coupon ends at NOW + 1h, so expired here

    repo.releaseRedemptions(order, later);

    assertThat(redeemed(coupon)).isZero();
    assertThat(endsAt(coupon)).isEqualTo(later.plus(PromoRepository.RETURN_EXTENSION));
  }

  @Test
  void uncommittedReservationReleaseDoesNotExtendCoupon() {
    UUID coupon = coupon(1);
    long buyer = user();
    issue(coupon, buyer);
    UUID order = Ids.newUuidV7();
    promo.reserve(order, buyer, List.of(coupon), LINES);
    Instant before = endsAt(coupon);

    repo.releaseRedemptions(order, NOW);

    assertThat(redeemed(coupon)).isZero();
    assertThat(endsAt(coupon)).isEqualTo(before);
  }

  @Test
  void walletListIsCappedAtWalletLimit() {
    long buyer = user();
    for (int i = 0; i <= PromoService.WALLET_LIMIT; i++) {
      issue(coupon(1), buyer);
    }

    assertThat(promo.wallet(buyer)).hasSize(PromoService.WALLET_LIMIT);
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param("p", "+8210" + System.nanoTime() % 100_000_000L)
        .query(Long.class)
        .single();
  }

  private static UUID coupon(int quota) {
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
            NOW.plusSeconds(3600),
            1,
            quota,
            "CLAIM",
            List.of(),
            false);
    repo.insertCoupon(id, CouponCodes.hash(id.toString()), spec, NOW);
    return id;
  }

  private static void issue(UUID coupon, long buyer) {
    repo.insertWallet(coupon, buyer);
  }

  private static Instant endsAt(UUID coupon) {
    return jdbc.sql("SELECT ends_at FROM promo_coupon WHERE id = :id")
        .param("id", coupon)
        .query((rs, n) -> rs.getTimestamp(1).toInstant())
        .single();
  }

  private static int redeemed(UUID coupon) {
    return jdbc.sql("SELECT redeemed_count FROM promo_coupon WHERE id = :id")
        .param("id", coupon)
        .query(Integer.class)
        .single();
  }
}
