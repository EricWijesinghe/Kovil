package com.kovil.auth.internal;

import java.util.Set;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Checks an OIDC id_token against a provider JWKS: signature, expiry and one of the trusted
 * issuers. The audience is checked by the caller, which knows its client id.
 */
final class SocialIdTokenVerifier {

  private final NimbusJwtDecoder decoder;

  SocialIdTokenVerifier(String jwksUri, Set<String> trustedIssuers) {
    this.decoder = NimbusJwtDecoder.withJwkSetUri(jwksUri).build();
    this.decoder.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefault(), issuerIn(trustedIssuers)));
  }

  /**
   * Throws {@link org.springframework.security.oauth2.jwt.JwtException} when the token is invalid.
   */
  Jwt verify(String idToken) {
    return decoder.decode(idToken);
  }

  private static OAuth2TokenValidator<Jwt> issuerIn(Set<String> trustedIssuers) {
    return token ->
        trustedIssuers.contains(String.valueOf(token.getIssuer()))
            ? OAuth2TokenValidatorResult.success()
            : OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", "Untrusted issuer", null));
  }
}
