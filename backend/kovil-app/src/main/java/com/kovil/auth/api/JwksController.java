package com.kovil.auth.api;

import com.nimbusds.jose.jwk.JWKSet;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public halves of the signing keys, current and rotated-out. Public route in SecurityConfig. */
@RestController
public class JwksController {

  private final Map<String, Object> jwks;

  public JwksController(JWKSet signingKeys) {
    this.jwks = signingKeys.toPublicJWKSet().toJSONObject();
  }

  @GetMapping("/.well-known/jwks.json")
  @PreAuthorize("permitAll()")
  public Map<String, Object> jwks() {
    return jwks;
  }
}
