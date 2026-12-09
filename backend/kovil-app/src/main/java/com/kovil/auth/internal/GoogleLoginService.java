package com.kovil.auth.internal;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.system.api.IntegrationCredentials;
import java.util.List;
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
  static final String WEB_KEY = "integrations.google_login.client_id";
  static final String IOS_KEY = "integrations.google_login.ios_client_id";
  static final String ANDROID_KEY = "integrations.google_login.android_client_id";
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
            List.of(WEB_KEY, IOS_KEY, ANDROID_KEY),
            credentials,
            new SocialIdTokenVerifier(jwksUri, ISSUERS),
            accounts,
            sessions,
            limiter);
  }

  /** Platform OAuth clients for the app; each is empty while unset, so its button stays hidden. */
  public Optional<String> webClientId() {
    return login.clientId(WEB_KEY);
  }

  public Optional<String> iosClientId() {
    return login.clientId(IOS_KEY);
  }

  public Optional<String> androidClientId() {
    return login.clientId(ANDROID_KEY);
  }

  public AuthDtos.Session signIn(String idToken, ClientInfo info) {
    return login.signIn(idToken, info);
  }
}
