package com.kovil.auth.internal;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.system.api.IntegrationCredentials;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Google sign-in from the native SDK id_token. Dormant until the control center enables
 * google_login and stores client_id; the customer app hides the button while {@link #clientId()} is
 * empty.
 */
@Service
public class GoogleLoginService {

  static final String PROVIDER = "GOOGLE";
  private static final Set<String> ISSUERS =
      Set.of("https://accounts.google.com", "accounts.google.com");

  private final IdTokenLogin login;

  GoogleLoginService(
      IntegrationCredentials credentials,
      SocialAccounts accounts,
      SessionService sessions,
      RateLimiter limiter,
      @Value("${kovil.auth.google.jwks-uri:https://www.googleapis.com/oauth2/v3/certs}")
          String jwksUri) {
    this.login =
        new IdTokenLogin(
            PROVIDER,
            LoginEvents.Method.GOOGLE_OIDC,
            "google_login",
            "integrations.google_login.client_id",
            credentials,
            new SocialIdTokenVerifier(jwksUri, ISSUERS),
            accounts,
            sessions,
            limiter);
  }

  public Optional<String> clientId() {
    return login.clientId();
  }

  public AuthDtos.Session signIn(String idToken, ClientInfo info) {
    return login.signIn(idToken, info);
  }
}
