package com.kovil.auth.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.system.api.IntegrationCredentials;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

/**
 * Kakao sign-in. Dormant until the control center holds enabled, client_id and client_secret; the
 * customer app hides the button while {@link #clientId()} is empty. The first sign-in creates the
 * CUSTOMER account and links the Kakao subject to it.
 */
@Service
public class KakaoLoginService {

  static final String PROVIDER = "KAKAO";
  static final String VENDOR = "kakao_login";
  static final String CLIENT_ID = "integrations.kakao_login.client_id";
  static final String CLIENT_SECRET = "integrations.kakao_login.client_secret";

  private final IntegrationCredentials credentials;
  private final KakaoOidcClient oidc;
  private final KakaoIdentityRepository identities;
  private final UserAccounts accounts;
  private final SessionService sessions;

  KakaoLoginService(
      IntegrationCredentials credentials,
      KakaoOidcClient oidc,
      KakaoIdentityRepository identities,
      UserAccounts accounts,
      SessionService sessions) {
    this.credentials = credentials;
    this.oidc = oidc;
    this.identities = identities;
    this.accounts = accounts;
    this.sessions = sessions;
  }

  /** The OAuth client id the app sends to Kakao, or empty when the button must stay hidden. */
  public Optional<String> clientId() {
    if (!credentials.enabled(VENDOR) || credentials.secret(CLIENT_SECRET).isEmpty()) {
      return Optional.empty();
    }
    return credentials.text(CLIENT_ID);
  }

  public AuthDtos.Session signIn(String code, String redirectUri, ClientInfo info) {
    String clientId = clientId().orElseThrow(KakaoLoginService::unavailable);
    String secret = credentials.secret(CLIENT_SECRET).orElseThrow(KakaoLoginService::unavailable);
    KakaoClaims claims = claims(code, redirectUri, clientId, secret);
    UserAccount user = resolve(claims, info.locale());
    if (user.status() != UserStatus.ACTIVE) {
      throw KakaoClaims.invalid();
    }
    return sessions.start(user, LoginEvents.Method.KAKAO_OIDC, info);
  }

  private KakaoClaims claims(String code, String redirectUri, String clientId, String secret) {
    try {
      Jwt jwt = oidc.verify(oidc.exchange(code, redirectUri, clientId, secret));
      return KakaoClaims.of(jwt, clientId);
    } catch (RestClientException | JwtException e) {
      throw KakaoClaims.invalid();
    }
  }

  private UserAccount resolve(KakaoClaims claims, String locale) {
    Optional<Long> linked = identities.userId(PROVIDER, claims.subject());
    if (linked.isPresent()) {
      return accounts.findById(linked.get()).orElseThrow(KakaoClaims::invalid);
    }
    Optional<String> email = claims.email();
    if (email.isPresent() && accounts.findByEmail(email.get()).isPresent()) {
      // Never auto-link by email: an existing account must be claimed by its own sign-in first.
      throw new ApiException(
          HttpStatus.CONFLICT,
          ErrorCode.EMAIL_TAKEN,
          "This email already has an account. Sign in with email first.");
    }
    UserAccount user =
        accounts.createCustomer(email.orElse(null), null, claims.nickname().orElse(null), locale);
    identities.link(PROVIDER, claims.subject(), user.id());
    return user;
  }

  private static ApiException unavailable() {
    return new ApiException(
        HttpStatus.SERVICE_UNAVAILABLE,
        ErrorCode.SERVICE_UNAVAILABLE,
        "Kakao sign-in is not available yet");
  }
}
