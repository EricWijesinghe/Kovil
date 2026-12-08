package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.auth.api.JwksController;
import com.kovil.shared.security.Role;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/** kid rotation: rotated-out keys keep verifying, new tokens carry the new kid, JWKS lists both. */
class JwtKeyRotationTest {

  private static final JwtConfig CONFIG = new JwtConfig();

  @Test
  void tokenSignedBeforeRotationStillVerifiesAfterRotation() throws Exception {
    ECKey oldKey = key("old");
    ECKey newKey = key("new");
    String oldToken = issue(new JWKSet(oldKey), UUID.randomUUID());

    JWKSet ring = new JWKSet(List.<JWK>of(newKey, oldKey.toPublicJWK()));
    JwtDecoder rotated = CONFIG.jwtDecoder(ring);

    assertThat(rotated.decode(oldToken).getSubject()).isNotBlank();
  }

  @Test
  void tokenIssuedAfterRotationCarriesNewKid() throws Exception {
    ECKey oldKey = key("old");
    ECKey newKey = key("new");
    JWKSet ring = new JWKSet(List.<JWK>of(newKey, oldKey.toPublicJWK()));
    String token = issue(ring, UUID.randomUUID());

    Jwt jwt = CONFIG.jwtDecoder(ring).decode(token);

    assertThat(jwt.getHeaders()).containsEntry("kid", "new");
  }

  @Test
  void jwksPublishesCurrentAndRotatedOutKeysWithoutPrivateMaterial() {
    ECKey newKey = key("new");
    ECKey oldKey = key("old");
    JWKSet ring = new JWKSet(List.<JWK>of(newKey, oldKey.toPublicJWK()));

    List<?> keys = (List<?>) new JwksController(ring).jwks().get("keys");

    assertThat(keys.stream().map(k -> String.valueOf(((Map<?, ?>) k).get("kid"))).toList())
        .containsExactly("new", "old");
    assertThat(keys.stream().noneMatch(k -> ((Map<?, ?>) k).containsKey("d"))).isTrue();
  }

  @Test
  void tokenFromUnknownKidIsRejected() throws Exception {
    ECKey newKey = key("new");
    String foreign = issue(new JWKSet(key("stranger")), UUID.randomUUID());
    JwtDecoder decoder = CONFIG.jwtDecoder(new JWKSet(newKey));

    assertThatThrownBy(() -> decoder.decode(foreign)).isInstanceOf(Exception.class);
  }

  @Test
  void duplicateKidInKeySetIsRejected() throws Exception {
    String json = new JWKSet(List.<JWK>of(key("same"), key("same"))).toString(false);

    assertThatThrownBy(() -> JwtConfig.parseKeys(json)).isInstanceOf(IllegalStateException.class);
  }

  private static String issue(JWKSet ring, UUID subject) throws Exception {
    AuthProperties props =
        new AuthProperties("{\"unused\":true}", "", null, null, null, null, null, 0);
    ECKey signing = CONFIG.signingKey(ring);
    TokenService tokens =
        new TokenService(
            CONFIG.jwtEncoder(CONFIG.jwkSource(signing)),
            signing,
            new MutableClock(Instant.now()),
            props);
    return tokens.issueAccess(
        subject, List.of(Role.CUSTOMER), UUID.randomUUID(), Audience.CUSTOMER);
  }

  private static ECKey key(String kid) {
    try {
      return new ECKeyGenerator(Curve.P_256).keyID(kid).generate();
    } catch (com.nimbusds.jose.JOSEException e) {
      throw new IllegalStateException(e);
    }
  }
}
