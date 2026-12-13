package com.kovil.auth.internal;

import com.kovil.shared.config.NonProdAdapters;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.security.Role;
import com.kovil.user.api.TestSellerAccountSeeded;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Creates the four stg test accounts once (idempotent on every start): email + password logins,
 * ADMIN for both admins with their TOTP factor when a secret is configured, and a {@link
 * TestSellerAccountSeeded} event so the seller module approves the test seller. Disabled by
 * default; refuses to start under prod. Emails and the password are never logged.
 */
@Component
@EnableConfigurationProperties(TestAccountsProperties.class)
class TestAccountSeeder {

  private static final Logger log = LoggerFactory.getLogger(TestAccountSeeder.class);
  static final String LOCALE = "ko";

  private final TestAccountsProperties props;
  private final UserAccounts accounts;
  private final IdentityRepository identities;
  private final PasswordEncoder encoder;
  private final FieldCipher cipher;
  private final ApplicationEventPublisher events;
  private final TransactionTemplate tx;

  TestAccountSeeder(
      TestAccountsProperties props,
      UserAccounts accounts,
      IdentityRepository identities,
      PasswordEncoder encoder,
      FieldCipher cipher,
      ApplicationEventPublisher events,
      TransactionTemplate tx,
      Environment environment) {
    if (props.enabled()) {
      NonProdAdapters.refuseInProd(environment, "test account seeder");
      props.requireComplete();
    }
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
    if (props.enabled()) {
      tx.executeWithoutResult(status -> seed());
    }
  }

  void seed() {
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
    UserAccount user =
        accounts
            .findByEmail(email)
            .orElseGet(() -> accounts.createCustomer(email, null, name, LOCALE));
    if (identities.findPassword(user.id()).isEmpty()) {
      identities.insertPassword(user.id(), hash);
    }
    return user;
  }

  /** Activates the admin's TOTP from a configured base32 secret, unless a factor already exists. */
  private void activateTotp(UserAccount admin, String base32Secret) {
    if (base32Secret == null || base32Secret.isBlank() || identities.hasTotp(admin.id())) {
      return;
    }
    byte[] key = Base32.decode(base32Secret);
    identities.insertTotp(admin.id(), cipher.encrypt(Base64.getEncoder().encodeToString(key)), 0L);
  }

  /** RFC 4648 base32 (no padding required), as authenticator apps export secrets. */
  static final class Base32 {
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int BITS = 5;
    private static final int BYTE = 8;

    private Base32() {}

    static byte[] decode(String text) {
      String clean = text.replace("=", "").replace(" ", "").toUpperCase(java.util.Locale.ROOT);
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
