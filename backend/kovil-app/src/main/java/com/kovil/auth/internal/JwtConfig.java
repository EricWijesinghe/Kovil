package com.kovil.auth.internal;

import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import java.text.ParseException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** ES256 signing: one P-256 key, public half served at /.well-known/jwks.json. */
@Configuration
@EnableConfigurationProperties(AuthProperties.class)
class JwtConfig {

  @Bean
  ECKey signingKey(AuthProperties properties) {
    try {
      ECKey key = ECKey.parse(properties.jwtJwk());
      if (!key.isPrivate() || key.getCurve() != Curve.P_256) {
        throw new IllegalStateException("kovil.auth.jwt-jwk must be a P-256 private JWK");
      }
      return key;
    } catch (ParseException e) {
      throw new IllegalStateException("kovil.auth.jwt-jwk is not a valid JWK", e);
    }
  }

  @Bean
  JWKSource<SecurityContext> jwkSource(ECKey signingKey) {
    return new ImmutableJWKSet<>(new JWKSet(signingKey));
  }

  @Bean
  JwtEncoder jwtEncoder(JWKSource<SecurityContext> jwkSource) {
    return new NimbusJwtEncoder(jwkSource);
  }

  @Bean
  JwtDecoder jwtDecoder(ECKey signingKey) {
    return NimbusJwtDecoder.withJwkSource(
            new ImmutableJWKSet<>(new JWKSet(signingKey.toPublicJWK())))
        .jwsAlgorithm(SignatureAlgorithm.ES256)
        .build();
  }
}
