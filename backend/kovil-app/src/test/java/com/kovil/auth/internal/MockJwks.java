package com.kovil.auth.internal;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * In-process stand-in for a provider: serves a JWKS for one RSA key, signs id_tokens with it, and
 * answers a Kakao-style token exchange with a preset id_token. Stays on 127.0.0.1.
 */
final class MockJwks implements AutoCloseable {

  static final String JWKS_PATH = "/.well-known/jwks.json";
  static final String TOKEN_PATH = "/oauth/token";

  private final RSAKey key;
  private final HttpServer server;
  private final AtomicReference<String> exchangeIdToken = new AtomicReference<>("");

  MockJwks() throws Exception {
    this.key = new RSAKeyGenerator(2048).keyID("test-key").generate();
    this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    String jwks = new JWKSet(key.toPublicJWK()).toString();
    server.createContext(JWKS_PATH, ex -> write(ex, 200, jwks));
    server.createContext(
        TOKEN_PATH, ex -> write(ex, 200, "{\"id_token\":\"" + exchangeIdToken.get() + "\"}"));
    server.start();
  }

  String baseUrl() {
    return "http://127.0.0.1:" + server.getAddress().getPort();
  }

  String jwksUri() {
    return baseUrl() + JWKS_PATH;
  }

  /** Makes the next token exchange return this id_token. */
  void exchangeReturns(String idToken) {
    exchangeIdToken.set(idToken);
  }

  /** An RS256 id_token signed by this server's key. */
  String idToken(String issuer, String audience, String subject, Map<String, Object> extra) {
    return sign(key, issuer, audience, subject, Instant.now().plusSeconds(300), extra);
  }

  /** Same claims, signed with a key the JWKS does not publish. */
  static String forgedIdToken(String issuer, String audience, String subject) throws Exception {
    RSAKey other = new RSAKeyGenerator(2048).keyID("other").generate();
    return sign(other, issuer, audience, subject, Instant.now().plusSeconds(300), Map.of());
  }

  String expiredIdToken(String issuer, String audience, String subject) {
    return sign(key, issuer, audience, subject, Instant.now().minusSeconds(3600), Map.of());
  }

  private static String sign(
      RSAKey signer,
      String issuer,
      String audience,
      String subject,
      Instant expiresAt,
      Map<String, Object> extra) {
    try {
      JWTClaimsSet.Builder claims =
          new JWTClaimsSet.Builder()
              .issuer(issuer)
              .audience(audience)
              .subject(subject)
              .issueTime(new Date())
              .expirationTime(Date.from(expiresAt));
      extra.forEach(claims::claim);
      SignedJWT jwt =
          new SignedJWT(
              new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signer.getKeyID()).build(),
              claims.build());
      jwt.sign(new RSASSASigner(signer));
      return jwt.serialize();
    } catch (Exception e) {
      throw new IllegalStateException("test token signing failed", e);
    }
  }

  private static void write(com.sun.net.httpserver.HttpExchange ex, int status, String body)
      throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    ex.getResponseHeaders().add("Content-Type", "application/json");
    ex.sendResponseHeaders(status, bytes.length);
    try (OutputStream out = ex.getResponseBody()) {
      out.write(bytes);
    }
  }

  @Override
  public void close() {
    server.stop(0);
  }
}
