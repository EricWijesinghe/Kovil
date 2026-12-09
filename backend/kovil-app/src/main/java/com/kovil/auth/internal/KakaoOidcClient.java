package com.kovil.auth.internal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** Kakao OIDC: exchanges the authorization code and verifies the id_token against Kakao's JWKS. */
@Component
class KakaoOidcClient {

  private static final String TOKEN_PATH = "/oauth/token";
  private static final String JWKS_PATH = "/.well-known/jwks.json";

  private final RestClient rest;
  private final NimbusJwtDecoder decoder;

  KakaoOidcClient(
      RestClient.Builder builder,
      @Value("${kovil.auth.kakao.base-url:https://kauth.kakao.com}") String baseUrl) {
    this.rest = builder.baseUrl(baseUrl).build();
    this.decoder = NimbusJwtDecoder.withJwkSetUri(baseUrl + JWKS_PATH).build();
    this.decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(baseUrl));
  }

  /** Returns the id_token from Kakao's token endpoint. Throws when Kakao rejects the code. */
  String exchange(String code, String redirectUri, String clientId, String clientSecret) {
    MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
    form.add("grant_type", "authorization_code");
    form.add("client_id", clientId);
    form.add("client_secret", clientSecret);
    form.add("redirect_uri", redirectUri);
    form.add("code", code);
    JsonNode body =
        rest.post()
            .uri(TOKEN_PATH)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(form)
            .retrieve()
            .body(JsonNode.class);
    String idToken = body == null ? "" : body.path("id_token").asString("");
    if (idToken.isBlank()) {
      throw KakaoClaims.invalid();
    }
    return idToken;
  }

  /** Signature, issuer and expiry. Audience is checked in KakaoClaims. */
  Jwt verify(String idToken) {
    return decoder.decode(idToken);
  }
}
