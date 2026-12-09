package com.kovil.auth.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Cloudflare Turnstile Siteverify. Fails closed: a missing secret stops startup, and any transport,
 * status or parse failure rejects the token. The secret and token are never logged.
 */
@Component
@Profile("!local")
class CloudflareTurnstileVerifier implements TurnstileVerifier {

  private static final Logger LOG = LoggerFactory.getLogger(CloudflareTurnstileVerifier.class);
  private static final Duration TIMEOUT = Duration.ofSeconds(5);
  private static final int HTTP_OK = 200;
  private static final String DEFAULT_SITEVERIFY =
      "https://challenges.cloudflare.com/turnstile/v0/siteverify";

  private final String secret;
  private final URI siteverify;
  private final HttpClient http;
  private final ObjectMapper json;

  CloudflareTurnstileVerifier(
      @Value("${kovil.turnstile.secret-key:}") String secret,
      @Value("${kovil.turnstile.siteverify-url:" + DEFAULT_SITEVERIFY + "}") String siteverify,
      @Value("${kovil.turnstile.site-key:}") String siteKey,
      ObjectMapper json) {
    if (secret == null || secret.isBlank()) {
      throw new IllegalStateException("kovil.turnstile.secret-key is required outside local");
    }
    if (siteKey == null || siteKey.isBlank()) {
      // Not fatal: the running task definition predates the key. Sign-in fails until it is set.
      LOG.warn("kovil.turnstile.site-key is blank: clients cannot obtain a Turnstile token");
    }
    this.secret = secret;
    this.siteverify = URI.create(siteverify);
    this.http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    this.json = json;
  }

  @Override
  public void verify(String token, String ip) {
    if (token == null || token.isBlank()) {
      throw rejected("missing");
    }
    if (!siteverify(token, ip)) {
      throw rejected("invalid");
    }
  }

  private boolean siteverify(String token, String ip) {
    HttpRequest request =
        HttpRequest.newBuilder(siteverify)
            .timeout(TIMEOUT)
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form(token, ip)))
            .build();
    try {
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != HTTP_OK) {
        LOG.warn("turnstile.siteverify status={}", response.statusCode());
        return false;
      }
      JsonNode body = json.readTree(response.body());
      return body.path("success").asBoolean(false);
    } catch (IOException | JacksonException e) {
      LOG.warn("turnstile.siteverify unavailable");
      return false;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    }
  }

  private String form(String token, String ip) {
    StringBuilder sb = new StringBuilder();
    sb.append("secret=").append(encode(secret)).append("&response=").append(encode(token));
    if (ip != null && !ip.isBlank()) {
      sb.append("&remoteip=").append(encode(ip));
    }
    return sb.toString();
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  private static ApiException rejected(String reason) {
    LOG.info("turnstile.rejected reason={}", reason);
    return new ApiException(
        HttpStatus.FORBIDDEN, ErrorCode.TURNSTILE_FAILED, "Bot check failed, please retry");
  }
}
