package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.system.api.IntegrationCredentials;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IdTokenLoginTest {

  private static final String ISSUER = "https://appleid.test";
  private static final String CLIENT_ID = "com.kovil.app";
  private static final ClientInfo INFO = new ClientInfo("203.0.113.7", "dev", "ua", "ko");

  private MockJwks jwks;
  private SocialAccounts accounts;
  private RateLimiter limiter;

  @BeforeEach
  void setUp() throws Exception {
    jwks = new MockJwks();
    accounts = mock(SocialAccounts.class);
    limiter = mock(RateLimiter.class);
  }

  @AfterEach
  void tearDown() {
    jwks.close();
  }

  @Test
  void dormantWhenVendorDisabledEvenWithClientIdStored() {
    IdTokenLogin login = login(false, CLIENT_ID);

    assertThat(login.clientIds()).isEmpty();
    assertThatThrownBy(() -> login.signIn("x", INFO))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.SERVICE_UNAVAILABLE));
    verifyNoInteractions(limiter, accounts);
  }

  @Test
  void dormantWhenClientIdBlank() {
    assertThat(login(true, " ").clientIds()).isEmpty();
  }

  @Test
  void rejectsTokenIssuedForAnotherAudience() {
    String token = jwks.idToken(ISSUER, "someone.else", "sub-1", Map.of());

    assertThatThrownBy(() -> login(true, CLIENT_ID).signIn(token, INFO))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_CREDENTIALS));
    verifyNoInteractions(accounts);
  }

  @Test
  void consumesSocialRateLimitBeforeVerifying() {
    String token = jwks.idToken(ISSUER, CLIENT_ID, "sub-1", Map.of());
    stubReached();

    assertThatThrownBy(() -> login(true, CLIENT_ID).signIn(token, INFO))
        .isInstanceOf(Reached.class);
    verify(limiter).consume(INFO.ip(), AuthRateLimits.SOCIAL_SIGN_IN);
  }

  @Test
  void passesVerifiedEmailWhenAppleSendsStringTrue() {
    String token =
        jwks.idToken(
            ISSUER,
            CLIENT_ID,
            "apple-sub",
            Map.of("email", "a@example.com", "email_verified", "true"));
    stubReached();

    assertThatThrownBy(() -> login(true, CLIENT_ID).signIn(token, INFO))
        .isInstanceOf(Reached.class);
    verify(accounts)
        .resolve("APPLE", "apple-sub", Optional.of("a@example.com"), Optional.empty(), "ko");
  }

  @Test
  void ignoresUnverifiedEmail() {
    String token =
        jwks.idToken(
            ISSUER,
            CLIENT_ID,
            "google-sub",
            Map.of("email", "a@example.com", "email_verified", false, "name", "Kim"));
    stubReached();

    assertThatThrownBy(() -> login(true, CLIENT_ID).signIn(token, INFO))
        .isInstanceOf(Reached.class);
    verify(accounts).resolve("APPLE", "google-sub", Optional.empty(), Optional.of("Kim"), "ko");
  }

  @Test
  void rejectsForgedSignature() throws Exception {
    String token = MockJwks.forgedIdToken(ISSUER, CLIENT_ID, "sub-1");

    assertThatThrownBy(() -> login(true, CLIENT_ID).signIn(token, INFO))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_CREDENTIALS));
    verifyNoInteractions(accounts);
  }

  private IdTokenLogin login(boolean enabled, String clientId) {
    IntegrationCredentials credentials =
        new IntegrationCredentials() {
          @Override
          public boolean enabled(String vendor) {
            return enabled;
          }

          @Override
          public Optional<String> secret(String key) {
            return Optional.empty();
          }

          @Override
          public Optional<String> text(String key) {
            return Optional.ofNullable(clientId);
          }

          @Override
          public Optional<String> alimtalkTemplate(String language, String templateKey) {
            return Optional.empty();
          }
        };
    return new IdTokenLogin(
        "APPLE",
        LoginEvents.Method.APPLE_OIDC,
        "apple_login",
        List.of("integrations.apple_login.client_id"),
        credentials,
        new SocialIdTokenVerifier(jwks.jwksUri(), Set.of(ISSUER)),
        accounts,
        null,
        limiter);
  }

  /**
   * Stops the flow right after verification; the account and session layers are tested elsewhere.
   */
  private void stubReached() {
    when(accounts.resolve(any(), any(), any(), any(), any())).thenThrow(new Reached());
  }

  private static final class Reached extends RuntimeException {
    private static final long serialVersionUID = 1L;
  }
}
