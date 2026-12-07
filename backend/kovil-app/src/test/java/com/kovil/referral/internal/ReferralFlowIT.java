package com.kovil.referral.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Needs Docker (CI). Attribution, reward idempotency and welcome-pack guards on real V34 tables.
 */
class ReferralFlowIT extends PostgresIntegrationTest {

  private static ReferralRepository repository;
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
    repository = new ReferralRepository(jdbc);
  }

  @Test
  void attributionRewardAndWelcomeAreIdempotent() {
    long referrer = user();
    long referee = user();
    repository.insertCodeIfAbsent(referrer, "ZZTOP234");
    assertThat(repository.findCode(referrer)).contains("ZZTOP234");
    assertThat(repository.findReferrerId("ZZTOP234")).contains(referrer);

    assertThat(repository.insertReferral(referrer, referee, "ZZTOP234", "ATTRIBUTED", null))
        .isEqualTo(1);
    assertThat(repository.insertReferral(referrer, referee, "ZZTOP234", "ATTRIBUTED", null))
        .isZero();

    Instant now = Instant.now();
    assertThat(repository.markRewarded(referralId(referee), 3_000L, 3_000L, now)).isEqualTo(1);
    assertThat(repository.markRewarded(referralId(referee), 3_000L, 3_000L, now)).isZero();
    assertThat(repository.tally(referrer)).isEqualTo(new ReferralRepository.Tally(1, 3_000L));
    assertThat(repository.rewardedPointsSince(referrer, now.minusSeconds(60))).isEqualTo(3_000L);

    assertThat(repository.insertWelcomePack(referee, "WELCOME_V1")).isTrue();
    assertThat(repository.insertWelcomePack(referee, "WELCOME_V1")).isFalse();
  }

  @Test
  void sameDeviceFingerprintIsDetectedAgainstReferrer() {
    long referrer = user();
    long referee = user();
    repository.insertFingerprint(referrer, "dev-hash", "ip-hash");

    assertThat(repository.sharesDeviceOrIpWithReferrer(referrer, "dev-hash", "other")).isTrue();
    assertThat(repository.sharesDeviceOrIpWithReferrer(referrer, "nope", "nope")).isFalse();
    assertThat(repository.samePhone(referrer, referee)).isFalse();
  }

  private static long user() {
    return jdbc.sql(
            "INSERT INTO users (public_id, locale) VALUES (gen_random_uuid(), 'ko') RETURNING id")
        .query(Long.class)
        .single();
  }

  private static long referralId(long refereeId) {
    return jdbc.sql("SELECT id FROM referrals WHERE referee_user_id = :referee")
        .param("referee", refereeId)
        .query(Long.class)
        .single();
  }
}
