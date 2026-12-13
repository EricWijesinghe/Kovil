package com.kovil.auth.internal;

import java.util.List;
import java.util.stream.Stream;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The four stg test accounts from the company test guide (setup item 4): one customer, one approved
 * seller and two admins (payout proposer and approver must differ). Off unless {@code enabled};
 * emails, the shared password and the admin TOTP secrets (base32) come from the platform secret
 * store, never the repo. Refused outside the stg, dev and test profiles.
 */
@ConfigurationProperties("kovil.test-accounts")
public record TestAccountsProperties(
    boolean enabled,
    String password,
    String customerEmail,
    String sellerEmail,
    String adminProposerEmail,
    String adminApproverEmail,
    String adminProposerTotpSecret,
    String adminApproverTotpSecret) {

  static final int MIN_PASSWORD = 16;

  /**
   * Throws when enabled but incomplete, so a half-configured stg fails at startup, not mid-test.
   */
  void requireComplete() {
    if (password == null || password.length() < MIN_PASSWORD) {
      throw new IllegalStateException(
          "kovil.test-accounts.password must be at least " + MIN_PASSWORD + " characters");
    }
    List<String> emails = emails();
    if (emails.stream().anyMatch(TestAccountsProperties::blank)) {
      throw new IllegalStateException("kovil.test-accounts needs all four account emails");
    }
    if (emails.stream().map(String::toLowerCase).distinct().count() != emails.size()) {
      throw new IllegalStateException(
          "kovil.test-accounts emails must be four different addresses");
    }
    if (blank(adminProposerTotpSecret) || blank(adminApproverTotpSecret)) {
      throw new IllegalStateException("kovil.test-accounts needs a TOTP secret for both admins");
    }
  }

  List<String> emails() {
    return Stream.of(customerEmail, sellerEmail, adminProposerEmail, adminApproverEmail).toList();
  }

  private static boolean blank(String value) {
    return value == null || value.isBlank();
  }

  /** Never print the password or TOTP secrets. */
  @Override
  public String toString() {
    return "TestAccountsProperties[enabled=" + enabled + ", secrets=redacted]";
  }
}
