package com.kovil.auth.internal;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.system.api.IntegrationCredentials;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserStatus;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

/**
 * Native id_token sign-in shared by Google and Apple: verify the token, link or create the account,
 * start a session. Dormant until the vendor is enabled and its client_id is stored.
 */
final class IdTokenLogin {

  private final String provider;
  private final LoginEvents.Method method;
  private final String vendor;
  private final List<String> clientIdKeys;
  private final IntegrationCredentials credentials;
  private final SocialIdTokenVerifier verifier;
  private final SocialAccounts accounts;
  private final SessionService sessions;
  private final RateLimiter limiter;

  IdTokenLogin(
      String provider,
      LoginEvents.Method method,
      String vendor,
      List<String> clientIdKeys,
      IntegrationCredentials credentials,
      SocialIdTokenVerifier verifier,
      SocialAccounts accounts,
      SessionService sessions,
      RateLimiter limiter) {
    this.provider = provider;
    this.method = method;
    this.vendor = vendor;
    this.clientIdKeys = List.copyOf(clientIdKeys);
    this.credentials = credentials;
    this.verifier = verifier;
    this.accounts = accounts;
    this.sessions = sessions;
    this.limiter = limiter;
  }

  /** One configured client id by key, or empty when the provider is dormant or the key is unset. */
  Optional<String> clientId(String key) {
    if (!clientIdKeys.contains(key) || !credentials.enabled(vendor)) {
      return Optional.empty();
    }
    return credentials.text(key).filter(id -> !id.isBlank());
  }

  /**
   * Every configured audience. A token may come from any of the platform clients of this provider.
   */
  Set<String> clientIds() {
    if (!credentials.enabled(vendor)) {
      return Set.of();
    }
    return clientIdKeys.stream()
        .map(key -> credentials.text(key).filter(id -> !id.isBlank()))
        .flatMap(Optional::stream)
        .collect(Collectors.toUnmodifiableSet());
  }

  /** True when the token audience names at least one allowed client. */
  static boolean audienceMatches(List<String> audience, Set<String> allowed) {
    return audience != null && audience.stream().anyMatch(allowed::contains);
  }

  AuthDtos.Session signIn(String idToken, ClientInfo info) {
    Set<String> audiences = clientIds();
    if (audiences.isEmpty()) {
      throw new ApiException(
          HttpStatus.SERVICE_UNAVAILABLE,
          ErrorCode.SERVICE_UNAVAILABLE,
          provider + " sign-in is not available yet");
    }
    limiter.consume(info.ip(), AuthRateLimits.SOCIAL_SIGN_IN);
    Jwt jwt = verify(idToken, audiences);
    UserAccount user =
        accounts.resolve(
            provider,
            jwt.getSubject(),
            verifiedEmail(jwt),
            Optional.ofNullable(jwt.getClaimAsString("name")).filter(n -> !n.isBlank()),
            info.locale());
    if (user.status() != UserStatus.ACTIVE) {
      throw SocialAccounts.invalidToken();
    }
    return sessions.start(user, method, info);
  }

  private Jwt verify(String idToken, Set<String> allowed) {
    try {
      Jwt jwt = verifier.verify(idToken);
      if (!audienceMatches(jwt.getAudience(), allowed) || jwt.getSubject() == null) {
        throw SocialAccounts.invalidToken();
      }
      return jwt;
    } catch (JwtException e) {
      throw SocialAccounts.invalidToken();
    }
  }

  /** Apple sends email_verified as the string "true"; Google sends a boolean. Both are accepted. */
  private static Optional<String> verifiedEmail(Jwt jwt) {
    Object verified = jwt.getClaim("email_verified");
    if (!(Boolean.TRUE.equals(verified) || "true".equals(verified))) {
      return Optional.empty();
    }
    return Optional.ofNullable(jwt.getClaimAsString("email")).filter(e -> !e.isBlank());
  }
}
