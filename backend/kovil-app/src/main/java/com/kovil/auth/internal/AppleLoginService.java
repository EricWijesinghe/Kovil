package com.kovil.auth.internal;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.system.api.IntegrationCredentials;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Sign in with Apple from the native SDK identity token. Dormant until the control center enables
 * apple_login and stores client_id; the customer app hides the button while {@link #clientId()} is
 * empty.
 */
@Service
public class AppleLoginService {

  static final String PROVIDER = "APPLE";
  static final String CLIENT_KEY = "integrations.apple_login.client_id";
  private static final Set<String> ISSUERS = Set.of("https://appleid.apple.com");

  private final IdTokenLogin login;

  AppleLoginService(
      IntegrationCredentials credentials,
      SocialAccounts accounts,
      SessionService sessions,
      RateLimiter limiter,
      @Value("${kovil.auth.apple.jwks-uri:https://appleid.apple.com/auth/keys}") String jwksUri) {
    this.login =
        new IdTokenLogin(
            PROVIDER,
            LoginEvents.Method.APPLE_OIDC,
            "apple_login",
            List.of(CLIENT_KEY),
            credentials,
            new SocialIdTokenVerifier(jwksUri, ISSUERS),
            accounts,
            sessions,
            limiter);
  }

  public Optional<String> clientId() {
    return login.clientId(CLIENT_KEY);
  }

  public AuthDtos.Session signIn(String idToken, ClientInfo info) {
    return login.signIn(idToken, info);
  }
}
