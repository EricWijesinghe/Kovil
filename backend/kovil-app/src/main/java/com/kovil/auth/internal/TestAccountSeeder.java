package com.kovil.auth.internal;

import com.kovil.shared.config.NonProdAdapters;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.security.Role;
import com.kovil.user.api.TestSellerAccountSeeded;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.util.Base64;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Creates the four stg test accounts once (idempotent on every start): email + password logins,
 * ADMIN for both admins with their TOTP factor when a secret is configured, and a {@link
 * TestSellerAccountSeeded} event so the seller module approves the test seller. Disabled by
 * default; refuses to start outside stg/dev/test. It never touches an account it did not create: an
 * existing user with a configured email must carry the seeder's display name and a password login,
 * otherwise seeding stops. Runs under an advisory lock, skips worker tasks, and logs a failure
 * instead of stopping the API. Emails, the password and secrets are never logged.
 */
@Component
@EnableConfigurationProperties(TestAccountsProperties.class)
class TestAccountSeeder {

  private static final Logger log = LoggerFactory.getLogger(TestAccountSeeder.class);
  static final String LOCALE = "ko";
  static final int MIN_TOTP_KEY_BYTES = 16;
  private static final long SEED_LOCK = 0x5EED_7E57L;

  private final TestAccountsProperties props;
  private final UserAccounts accounts;
  private final IdentityRepository identities;
  private final PasswordEncoder encoder;
  private final FieldCipher cipher;
  private final ApplicationEventPublisher events;
  private final TransactionTemplate tx;
  private final JdbcClient jdbc;
  private final boolean worker;

  TestAccountSeeder(
      TestAccountsProperties props,
      UserAccounts accounts,
      IdentityRepository identities,
      PasswordEncoder encoder,
      FieldCipher cipher,
      ApplicationEventPublisher events,
      TransactionTemplate tx,
      JdbcClient jdbc,
      Environment environment) {
    if (props.enabled()) {
      NonProdAdapters.requireTestProfile(environment, "test account seeder");
      props.requireComplete();
    }
    this.jdbc = jdbc;
    this.worker = environment.acceptsProfiles(Profiles.of("worker"));
    this.props = props;
    this.accounts = accounts;
    this.identities = identities;
    this.encoder = encoder;
    this.cipher = cipher;
    this.events = events;
    this.tx = tx;
  }

  @EventListener(ApplicationReadyEvent.class)
  void onReady() {
    if (!props.enabled() || worker) {
      return;
    }
    try {
      tx.executeWithoutResult(status -> seed());
    } catch (RuntimeException e) {
      log.error("test account seeding failed cause={}", e.getClass().getSimpleName());
    }
  }

  void seed() {
    jdbc.sql("SELECT 1 FROM (SELECT pg_advisory_xact_lock(:k)) AS l")
        .param("k", SEED_LOCK)
        .query(Integer.class)
        .single();
    String hash = encoder.encode(props.password());
    ensureLogin(props.customerEmail(), "Test Customer", hash);
    UserAccount seller = ensureLogin(props.sellerEmail(), "테스트 판매자", hash);
    UserAccount proposer = ensureAdmin(props.adminProposerEmail(), "테스트 관리자 A", hash);
    UserAccount approver = ensureAdmin(props.adminApproverEmail(), "테스트 관리자 B", hash);
    activateTotp(proposer, props.adminProposerTotpSecret());
    activateTotp(approver, props.adminApproverTotpSecret());
    events.publishEvent(new TestSellerAccountSeeded(seller.id(), proposer.id()));
    log.info("test accounts seeded (stg only)");
  }

  private UserAccount ensureAdmin(String email, String name, String hash) {
    UserAccount user = ensureLogin(email, name, hash);
    accounts.grantRoleIfAbsent(user.id(), Role.ADMIN);
    return user;
  }

  private UserAccount ensureLogin(String email, String name, String hash) {
    return accounts
        .findByEmail(email)
        .map(u -> requireSeeded(u, name))
        .orElseGet(() -> create(email, name, hash));
  }

  private UserAccount create(String email, String name, String hash) {
    UserAccount user = accounts.createCustomer(email, null, name, LOCALE);
    identities.insertPassword(user.id(), hash);
    return user;
  }

  /** An existing account is reused only if this seeder made it; a real user is never taken over. */
  private UserAccount requireSeeded(UserAccount user, String name) {
    boolean seeded =
        name.equals(user.displayName())
            && user.status() == UserStatus.ACTIVE
            && identities.findPassword(user.id()).isPresent();
    if (!seeded) {
      throw new IllegalStateException(
          "a configured test-account email belongs to an account the seeder did not create");
    }
    return user;
  }

  /** Activates the admin's TOTP from a configured base32 secret, unless a factor already exists. */
  private void activateTotp(UserAccount admin, String base32Secret) {
    if (base32Secret == null || base32Secret.isBlank() || identities.hasTotp(admin.id())) {
      return;
    }
    byte[] key = Base32.decode(base32Secret);
    if (key.length < MIN_TOTP_KEY_BYTES) {
      throw new IllegalStateException("TOTP secret must decode to at least 128 bits");
    }
    identities.insertTotp(admin.id(), cipher.encrypt(Base64.getEncoder().encodeToString(key)), 0L);
  }

  /** RFC 4648 base32 (no padding required), as authenticator apps export secrets. */
  static final class Base32 {
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int BITS = 5;
    private static final int BYTE = 8;

    private Base32() {}

    static byte[] decode(String text) {
      String clean = text.replaceAll("[\\s=]", "").toUpperCase(Locale.ROOT);
      byte[] out = new byte[clean.length() * BITS / BYTE];
      int buffer = 0;
      int bits = 0;
      int index = 0;
      for (char c : clean.toCharArray()) {
        int value = ALPHABET.indexOf(c);
        if (value < 0) {
          throw new IllegalStateException("TOTP secret is not base32");
        }
        buffer = (buffer << BITS) | value;
        bits += BITS;
        if (bits >= BYTE) {
          out[index++] = (byte) (buffer >> (bits - BYTE));
          bits -= BYTE;
        }
      }
      return out;
    }
  }
}
