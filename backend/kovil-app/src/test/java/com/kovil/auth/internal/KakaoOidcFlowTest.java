package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.RestClient;

/** Kakao code exchange and id_token verification, against a mocked token endpoint and JWKS. */
class KakaoOidcFlowTest {

  private static final String CLIENT_ID = "kakao-rest-key";

  private MockJwks jwks;
  private KakaoOidcClient client;

  @BeforeEach
  void setUp() throws Exception {
    jwks = new MockJwks();
    client = new KakaoOidcClient(RestClient.builder(), jwks.baseUrl());
  }

  @AfterEach
  void tearDown() {
    jwks.close();
  }

  @Test
  void exchangesCodeThenVerifiesIdTokenAgainstKakaoJwks() {
    jwks.exchangeReturns(
        jwks.idToken(
            jwks.baseUrl(),
            CLIENT_ID,
            "kakao-123",
            Map.of("email", "kim@example.com", "email_verified", true, "nickname", "Kim")));

    Jwt jwt = client.verify(client.exchange("auth-code", "kovil://kakao", CLIENT_ID, "secret"));
    KakaoClaims claims = KakaoClaims.of(jwt, CLIENT_ID);

    assertThat(claims.subject()).isEqualTo("kakao-123");
    assertThat(claims.email()).contains("kim@example.com");
    assertThat(claims.nickname()).contains("Kim");
  }

  @Test
  void rejectsIdTokenIssuedForAnotherKakaoApp() {
    jwks.exchangeReturns(jwks.idToken(jwks.baseUrl(), "other-app", "kakao-123", Map.of()));

    Jwt jwt = client.verify(client.exchange("auth-code", "kovil://kakao", CLIENT_ID, "secret"));

    assertThatThrownBy(() -> KakaoClaims.of(jwt, CLIENT_ID)).isInstanceOf(ApiException.class);
  }

  @Test
  void rejectsForgedIdToken() throws Exception {
    jwks.exchangeReturns(MockJwks.forgedIdToken(jwks.baseUrl(), CLIENT_ID, "kakao-123"));
    String token = client.exchange("auth-code", "kovil://kakao", CLIENT_ID, "secret");

    assertThatThrownBy(() -> client.verify(token)).isInstanceOf(RuntimeException.class);
  }

  @Test
  void rejectsExchangeWithoutIdToken() {
    jwks.exchangeReturns("");

    assertThatThrownBy(() -> client.exchange("auth-code", "kovil://kakao", CLIENT_ID, "secret"))
        .isInstanceOf(ApiException.class);
  }
}
