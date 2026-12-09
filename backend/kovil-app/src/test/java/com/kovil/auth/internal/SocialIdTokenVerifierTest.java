package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

class SocialIdTokenVerifierTest {

  private static final String ISSUER = "https://issuer.test";
  private static final String AUDIENCE = "kovil-ios";

  private MockJwks jwks;
  private SocialIdTokenVerifier verifier;

  @BeforeEach
  void setUp() throws Exception {
    jwks = new MockJwks();
    verifier = new SocialIdTokenVerifier(jwks.jwksUri(), Set.of(ISSUER));
  }

  @AfterEach
  void tearDown() {
    jwks.close();
  }

  @Test
  void acceptsTokenSignedByPublishedKeyFromTrustedIssuer() {
    String token = jwks.idToken(ISSUER, AUDIENCE, "sub-1", Map.of());

    assertThat(verifier.verify(token).getSubject()).isEqualTo("sub-1");
  }

  @Test
  void rejectsUntrustedIssuer() {
    String token = jwks.idToken("https://evil.test", AUDIENCE, "sub-1", Map.of());

    assertThatThrownBy(() -> verifier.verify(token)).isInstanceOf(JwtException.class);
  }

  @Test
  void rejectsExpiredToken() {
    String token = jwks.expiredIdToken(ISSUER, AUDIENCE, "sub-1");

    assertThatThrownBy(() -> verifier.verify(token)).isInstanceOf(JwtException.class);
  }

  @Test
  void rejectsTokenSignedByUnpublishedKey() throws Exception {
    String token = MockJwks.forgedIdToken(ISSUER, AUDIENCE, "sub-1");

    assertThatThrownBy(() -> verifier.verify(token)).isInstanceOf(JwtException.class);
  }
}
