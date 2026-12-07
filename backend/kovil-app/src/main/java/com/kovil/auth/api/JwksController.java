package com.kovil.auth.api;

import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public half of the signing key. Public route, listed in SecurityConfig.PUBLIC_ROUTES. */
@RestController
public class JwksController {

  private final Map<String, Object> jwks;

  public JwksController(ECKey signingKey) {
    this.jwks = new JWKSet(signingKey.toPublicJWK()).toJSONObject();
  }

  @GetMapping("/.well-known/jwks.json")
  @PreAuthorize("permitAll()")
  public Map<String, Object> jwks() {
    return jwks;
  }
}
