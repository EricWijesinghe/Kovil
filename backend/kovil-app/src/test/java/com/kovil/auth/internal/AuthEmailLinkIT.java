package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.auth.api.EmailLinkPurpose;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Real SQL for single-use email links, password replacement and social-link lookup. Needs Docker.
 */
class AuthEmailLinkIT extends PostgresIntegrationTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final Instant LATER = NOW.plusSeconds(1800);

  private static JdbcClient jdbc;
  private static EmailLinkRepository links;
  private static IdentityRepository identities;

  @BeforeAll
  static void migrateAndWire() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    DataSource ds =
        new DriverManagerDataSource(
            POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    jdbc = JdbcClient.create(ds);
    links = new EmailLinkRepository(jdbc);
    identities = new IdentityRepository(jdbc);
  }

  @Test
  void linkIsConsumedExactlyOnce() {
    long userId = newUser();
    String hash = hashOf("once");
    links.insert(userId, EmailLinkPurpose.RESET_PASSWORD, hash, LATER);

    assertThat(links.consume(EmailLinkPurpose.RESET_PASSWORD, hash, NOW)).contains(userId);
    assertThat(links.consume(EmailLinkPurpose.RESET_PASSWORD, hash, NOW)).isEmpty();
  }

  @Test
  void expiredOrWrongPurposeLinkIsNotConsumed() {
    long userId = newUser();
    String expired = hashOf("expired");
    links.insert(userId, EmailLinkPurpose.RESET_PASSWORD, expired, NOW);
    String verify = hashOf("verify");
    links.insert(userId, EmailLinkPurpose.VERIFY_EMAIL, verify, LATER);

    assertThat(links.consume(EmailLinkPurpose.RESET_PASSWORD, expired, NOW)).isEmpty();
    assertThat(links.consume(EmailLinkPurpose.RESET_PASSWORD, verify, NOW)).isEmpty();
  }

  @Test
  void verifiedOnlyAfterVerifyLinkIsUsed() {
    long userId = newUser();
    String hash = hashOf("verify-me");
    assertThat(links.verified(userId)).isFalse();
    links.insert(userId, EmailLinkPurpose.VERIFY_EMAIL, hash, LATER);

    assertThat(links.verified(userId)).isFalse();
    links.consume(EmailLinkPurpose.VERIFY_EMAIL, hash, NOW);
    assertThat(links.verified(userId)).isTrue();
  }

  @Test
  void replacePasswordClearsLockAndFailures() {
    long userId = newUser();
    identities.insertPassword(userId, "old-hash");
    long identityId = identities.findPassword(userId).orElseThrow().id();
    identities.setFailures(identityId, 5, LATER);

    identities.replacePassword(identityId, "new-hash");

    IdentityRepository.PasswordIdentity after = identities.findPassword(userId).orElseThrow();
    assertThat(after.secretHash()).isEqualTo("new-hash");
    assertThat(after.failedAttempts()).isZero();
    assertThat(after.lockedUntil()).isNull();
  }

  @Test
  void socialLinkIsFoundPerProvider() {
    long userId = newUser();
    assertThat(identities.hasSocialLink(userId, "KAKAO")).isFalse();
    jdbc.sql(
            "INSERT INTO user_social_identity (provider, subject, user_id) VALUES ('KAKAO', :s, :u)")
        .param("s", "kakao-subject-" + userId)
        .param("u", userId)
        .update();

    assertThat(identities.hasSocialLink(userId, "KAKAO")).isTrue();
  }

  private static long newUser() {
    return jdbc.sql("INSERT INTO users (public_id) VALUES (gen_random_uuid()) RETURNING id")
        .query(Long.class)
        .single();
  }

  private static String hashOf(String seed) {
    return RefreshTokenService.hash(seed + UUID.randomUUID());
  }
}
