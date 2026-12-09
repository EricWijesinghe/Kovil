package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class KakaoClaimsTest {

  private static final String CLIENT_ID = "kovil-client";

  @Test
  void acceptsTokenForOurClientAndTrustsVerifiedEmail() {
    Jwt jwt = token(List.of(CLIENT_ID), "123", true, "user@example.com");

    KakaoClaims claims = KakaoClaims.of(jwt, CLIENT_ID);

    assertThat(claims.subject()).isEqualTo("123");
    assertThat(claims.email()).contains("user@example.com");
  }

  @Test
  void ignoresUnverifiedEmail() {
    Jwt jwt = token(List.of(CLIENT_ID), "123", false, "user@example.com");

    assertThat(KakaoClaims.of(jwt, CLIENT_ID).email()).isEmpty();
  }

  @Test
  void rejectsTokenIssuedForAnotherClient() {
    Jwt jwt = token(List.of("someone-else"), "123", true, "user@example.com");

    assertThatThrownBy(() -> KakaoClaims.of(jwt, CLIENT_ID)).isInstanceOf(ApiException.class);
  }

  @Test
  void rejectsBlankSubject() {
    Jwt jwt = token(List.of(CLIENT_ID), " ", true, "user@example.com");

    assertThatThrownBy(() -> KakaoClaims.of(jwt, CLIENT_ID)).isInstanceOf(ApiException.class);
  }

  private static Jwt token(List<String> audience, String subject, boolean verified, String email) {
    Instant now = Instant.now();
    return Jwt.withTokenValue("opaque")
        .header("alg", "RS256")
        .audience(audience)
        .subject(subject)
        .claim("email_verified", verified)
        .claim("email", email)
        .issuedAt(now)
        .expiresAt(now.plusSeconds(300))
        .build();
  }
}
