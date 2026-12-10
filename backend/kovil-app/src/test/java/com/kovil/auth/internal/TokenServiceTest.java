package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.kovil.rbac.RolePermissionService;
import com.kovil.shared.security.Role;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jwt.SignedJWT;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

/** Round-trips real ES256 tokens through the production encoder and decoder beans. */
class TokenServiceTest {

  @Test
  void customerTokenLivesFifteenMinutesAndCarriesClaims() throws Exception {
    Fixture f = new Fixture();
    UUID user = UUID.randomUUID();
    UUID sid = UUID.randomUUID();

    Jwt jwt =
        f.decoder.decode(
            f.tokens.issueAccess(user, List.of(Role.CUSTOMER), sid, Audience.CUSTOMER));

    assertThat(jwt.getSubject()).isEqualTo(user.toString());
    assertThat(jwt.getClaimAsStringList("roles")).containsExactly("CUSTOMER");
    assertThat(jwt.getClaimAsString("sid")).isEqualTo(sid.toString());
    assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()))
        .isEqualTo(Duration.ofMinutes(15));
  }

  @Test
  void staffTokenLivesFiveMinutes() throws Exception {
    Fixture f = new Fixture();

    Jwt jwt =
        f.decoder.decode(
            f.tokens.issueAccess(
                UUID.randomUUID(), List.of(Role.ADMIN), UUID.randomUUID(), Audience.STAFF));

    assertThat(jwt.getAudience()).containsExactly("STAFF");
    assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()))
        .isEqualTo(Duration.ofMinutes(5));
  }

  @Test
  void enrollmentTokenIsCustomerOnlyScopedAndShort() throws Exception {
    Fixture f = new Fixture();
    UUID user = UUID.randomUUID();

    Jwt jwt = f.decoder.decode(f.tokens.issueEnrollment(user, UUID.randomUUID()));

    assertThat(jwt.getSubject()).isEqualTo(user.toString());
    assertThat(jwt.getClaimAsString("scope")).isEqualTo("mfa_enroll");
    assertThat(jwt.getClaimAsStringList("roles")).containsExactly("CUSTOMER");
    assertThat(jwt.getAudience()).containsExactly("CUSTOMER");
    assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()))
        .isEqualTo(Duration.ofMinutes(10));
    assertThat(SecurityConfig.authorities(jwt, mock(RolePermissionService.class), 1L))
        .extracting(a -> a.getAuthority())
        .containsExactly("SCOPE_mfa_enroll");
  }

  @Test
  void tokenFromAnotherKeyIsRejected() throws Exception {
    Fixture f = new Fixture();
    Fixture other = new Fixture();
    String foreign =
        other.tokens.issueAccess(
            UUID.randomUUID(), List.of(Role.CUSTOMER), UUID.randomUUID(), Audience.CUSTOMER);

    assertThatThrownBy(() -> f.decoder.decode(foreign)).isInstanceOf(Exception.class);
  }

  /**
   * Kid rotation: a rotated-out key still verifies while it is in the set, and not once dropped.
   */
  @Test
  void rotatedOutKeyVerifiesUntilDroppedFromSet() throws Exception {
    ECKey oldKey = new ECKeyGenerator(Curve.P_256).keyID("old").generate();
    ECKey newKey = new ECKeyGenerator(Curve.P_256).keyID("new").generate();
    String oldToken = issueWith(oldKey);
    String newToken = issueWith(newKey);

    assertThat(SignedJWT.parse(newToken).getHeader().getKeyID()).isEqualTo("new");
    assertThat(decoderFor(newKey, oldKey).decode(oldToken).getSubject()).isNotNull();
    assertThatThrownBy(() -> decoderFor(newKey).decode(oldToken)).isInstanceOf(Exception.class);
  }

  private static String issueWith(ECKey signing) {
    AuthProperties props =
        new AuthProperties(signing.toJSONString(), "", null, null, null, null, null, 0);
    JwtConfig config = new JwtConfig();
    JwtEncoder encoder = config.jwtEncoder(config.jwkSource(signing));
    return new TokenService(encoder, signing, new MutableClock(Instant.now()), props)
        .issueAccess(
            UUID.randomUUID(), List.of(Role.CUSTOMER), UUID.randomUUID(), Audience.CUSTOMER);
  }

  /** Decoder over a key set; the first key is the signing key. */
  private static JwtDecoder decoderFor(ECKey... keys) throws Exception {
    List<String> jwks = Arrays.stream(keys).map(ECKey::toJSONString).toList();
    String json = "{\"keys\":[" + String.join(",", jwks) + "]}";
    return new JwtConfig().jwtDecoder(JwtConfig.parseKeys(json));
  }

  @Test
  void rolesMapToAuthorities() throws Exception {
    Fixture f = new Fixture();
    Jwt jwt =
        f.decoder.decode(
            f.tokens.issueAccess(
                UUID.randomUUID(),
                List.of(Role.ADMIN, Role.CUSTOMER),
                UUID.randomUUID(),
                Audience.STAFF));

    RolePermissionService perms = mock(RolePermissionService.class);
    assertThat(SecurityConfig.authorities(jwt, perms, 1L))
        .extracting(a -> a.getAuthority())
        .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_CUSTOMER");
  }

  @Test
  void publicOnlyJwkIsRejectedAtStartup() throws Exception {
    ECKey pub = new ECKeyGenerator(Curve.P_256).keyID("k").generate().toPublicJWK();
    AuthProperties props =
        new AuthProperties(pub.toJSONString(), "", null, null, null, null, null, 0);

    assertThatThrownBy(() -> new JwtConfig().signingKeys(props))
        .isInstanceOf(IllegalStateException.class);
  }

  /** One signing key and the production beans built from it. */
  private static final class Fixture {

    final JwtDecoder decoder;
    final TokenService tokens;

    Fixture() throws Exception {
      ECKey key = new ECKeyGenerator(Curve.P_256).keyID("test-" + UUID.randomUUID()).generate();
      AuthProperties props =
          new AuthProperties(key.toJSONString(), "", null, null, null, null, null, 0);
      JwtConfig config = new JwtConfig();
      JWKSet keys = config.signingKeys(props);
      ECKey signing = config.signingKey(keys);
      JwtEncoder encoder = config.jwtEncoder(config.jwkSource(signing));
      decoder = config.jwtDecoder(keys);
      tokens = new TokenService(encoder, signing, new MutableClock(Instant.now()), props);
    }
  }
}
