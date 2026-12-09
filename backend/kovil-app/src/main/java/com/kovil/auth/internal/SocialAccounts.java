package com.kovil.auth.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Maps a verified provider subject to a Kovil account, creating a CUSTOMER on first sign-in. Never
 * links by email: an existing email account must be claimed by its own sign-in first.
 */
@Component
class SocialAccounts {

  private final SocialIdentityRepository identities;
  private final UserAccounts accounts;

  SocialAccounts(SocialIdentityRepository identities, UserAccounts accounts) {
    this.identities = identities;
    this.accounts = accounts;
  }

  UserAccount resolve(
      String provider,
      String subject,
      Optional<String> email,
      Optional<String> nickname,
      String locale) {
    Optional<Long> linked = identities.userId(provider, subject);
    if (linked.isPresent()) {
      return accounts.findById(linked.get()).orElseThrow(SocialAccounts::invalidToken);
    }
    if (email.isPresent() && accounts.findByEmail(email.get()).isPresent()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.EMAIL_TAKEN,
          "This email already has an account. Sign in with email first.");
    }
    UserAccount user =
        accounts.createCustomer(email.orElse(null), null, nickname.orElse(null), locale);
    identities.link(provider, subject, user.id());
    return user;
  }

  static ApiException invalidToken() {
    return new ApiException(
        HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid sign-in token");
  }
}
