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

  String issueAccess(UUID subject, List<Role> roles, UUID sessionId, Audience audience) {
    Instant now = clock.instant();
    Duration ttl =
        audience == Audience.STAFF ? properties.staffAccessTtl() : properties.customerAccessTtl();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .subject(subject.toString())
            .issuedAt(now)
            .expiresAt(now.plus(ttl))
            .claim("roles", roles.stream().map(Role::name).toList())
            .claim("sid", sessionId.toString())
            .claim("aud", audience.name())
            .id(UUID.randomUUID().toString())
            .build();
    JwsHeader header = JwsHeader.with(SignatureAlgorithm.ES256).keyId(keyId).build();
    return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
  }
}
