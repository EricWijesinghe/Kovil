package com.kovil.auth.internal;

import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.util.JSONObjectUtils;
import java.text.ParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;

/**
 * ES256 signing. The first key of the set signs; every key's public half is published at
 * /.well-known/jwks.json and accepted by the decoder, so a rotated-out key keeps verifying its
 * tokens. Keys need distinct kids. The set comes from Secrets Manager when a secret id is set.
 */
@Configuration
@EnableConfigurationProperties(AuthProperties.class)
class JwtConfig {

  @Bean
  JWKSet signingKeys(AuthProperties properties) {
    String json =
        properties.jwtJwkSecretId().isEmpty()
            ? properties.jwtJwk()
            : fetchSecret(properties.jwtJwkSecretId());
    return parseKeys(json);
  }

  @Bean
  ECKey signingKey(JWKSet signingKeys) {
    return (ECKey) signingKeys.getKeys().get(0);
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
  JwtDecoder jwtDecoder(JWKSet signingKeys) {
    return NimbusJwtDecoder.withJwkSource(new ImmutableJWKSet<>(signingKeys.toPublicJWKSet()))
        .jwsAlgorithm(SignatureAlgorithm.ES256)
        .build();
  }

  /** Accepts one JWK (single key) or a JWK Set whose first key is the private signing key. */
  static JWKSet parseKeys(String json) {
    try {
      JWKSet set =
          JSONObjectUtils.parse(json).containsKey("keys")
              ? JWKSet.parse(json)
              : new JWKSet(ECKey.parse(json));
      validate(set.getKeys());
      return set;
    } catch (ParseException e) {
      throw new IllegalStateException("kovil.auth jwt key is not a valid JWK or JWK Set", e);
    }
  }

  private static void validate(List<JWK> keys) {
    if (keys.isEmpty() || !isP256(keys.get(0)) || !keys.get(0).isPrivate()) {
      throw new IllegalStateException("first kovil.auth jwt key must be a P-256 private JWK");
    }
    Set<String> kids = new HashSet<>();
    for (JWK key : keys) {
      if (!isP256(key) || key.getKeyID() == null || !kids.add(key.getKeyID())) {
        throw new IllegalStateException("every kovil.auth jwt key needs a unique P-256 kid");
      }
    }
  }

  private static boolean isP256(JWK key) {
    return key instanceof ECKey ec && ec.getCurve() == Curve.P_256;
  }

  private static String fetchSecret(String secretId) {
    try (SecretsManagerClient client = SecretsManagerClient.create()) {
      String value = client.getSecretValue(r -> r.secretId(secretId)).secretString();
      if (value == null) {
        throw new IllegalStateException("jwt key secret has no string value");
      }
      return value;
    }
  }
}
