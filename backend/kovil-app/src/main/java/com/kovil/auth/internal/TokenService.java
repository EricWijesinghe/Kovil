package com.kovil.auth.internal;

import com.kovil.shared.security.Role;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Signs ES256 access tokens. Claims: sub (public user id), roles, sid (session family, used for
 * logout), jti. Roles are read at issue time; they are not re-checked until the token expires.
 * Enrollment-only tokens add {@code scope=mfa_enroll} (ADR-063, see SecurityConfig).
 */
@Service
class TokenService {

  private final JwtEncoder encoder;
  private final String keyId;
  private final Clock clock;
  private final AuthProperties properties;

  TokenService(
      JwtEncoder encoder,
      com.nimbusds.jose.jwk.ECKey signingKey,
      Clock clock,
      AuthProperties properties) {
    this.encoder = encoder;
    this.keyId = signingKey.getKeyID();
    this.clock = clock;
    this.properties = properties;
  }

  static final String SCOPE_CLAIM = "scope";
  static final String ENROLL_SCOPE = "mfa_enroll";
  static final Duration ENROLL_TTL = Duration.ofMinutes(10);

  String issueAccess(UUID subject, List<Role> roles, UUID sessionId, Audience audience) {
    Duration ttl =
        audience == Audience.STAFF ? properties.staffAccessTtl() : properties.customerAccessTtl();
    return encode(claims(subject, roles, sessionId, audience, ttl).build());
  }

  /** Bootstrap MFA enrollment only: CUSTOMER, 10 minutes, no refresh family behind it. */
  String issueEnrollment(UUID subject, UUID sessionId) {
    return encode(
        claims(subject, List.of(Role.CUSTOMER), sessionId, Audience.CUSTOMER, ENROLL_TTL)
            .claim(SCOPE_CLAIM, ENROLL_SCOPE)
            .build());
  }

  private JwtClaimsSet.Builder claims(
      UUID subject, List<Role> roles, UUID sessionId, Audience audience, Duration ttl) {
    Instant now = clock.instant();
    return JwtClaimsSet.builder()
        .subject(subject.toString())
        .issuedAt(now)
        .expiresAt(now.plus(ttl))
        .claim("roles", roles.stream().map(Role::name).toList())
        .claim("sid", sessionId.toString())
        .claim("aud", audience.name())
        .id(UUID.randomUUID().toString());
  }

  private String encode(JwtClaimsSet claims) {
    JwsHeader header = JwsHeader.with(SignatureAlgorithm.ES256).keyId(keyId).build();
    return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
  }
}
