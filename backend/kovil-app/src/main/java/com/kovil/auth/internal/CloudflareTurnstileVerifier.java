package com.kovil.auth.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.system.api.IntegrationCredentials;
import com.kovil.system.api.IntegrationProbe;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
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
 * Cloudflare Turnstile Siteverify. The secret comes from the developer console store first, env
 * second, read per call so a key entered after deploy takes effect without a restart. Fails closed:
 * no secret, or any transport, status or parse failure, rejects the token. The secret and token are
 * never logged. Also the Test-connection probe for the {@code turnstile} vendor.
 */
@Component
@Profile("!local")
class CloudflareTurnstileVerifier implements TurnstileVerifier, IntegrationProbe {

  static final String VENDOR = "turnstile";
  static final String SECRET_KEY = "integrations.turnstile.secret_key";
  static final String SITE_KEY = "integrations.turnstile.site_key";
  private static final String PROBE_TOKEN = "kovil-connection-test";
  private static final String BAD_SECRET = "invalid-input-secret";

  private static final Logger LOG = LoggerFactory.getLogger(CloudflareTurnstileVerifier.class);
  private static final Duration TIMEOUT = Duration.ofSeconds(5);
  private static final int HTTP_OK = 200;
  private static final String DEFAULT_SITEVERIFY =
      "https://challenges.cloudflare.com/turnstile/v0/siteverify";

  private final String envSecret;
  private final URI siteverify;
  private final HttpClient http;
  private final ObjectMapper json;
  private final IntegrationCredentials credentials;

  CloudflareTurnstileVerifier(
      @Value("${kovil.turnstile.secret-key:}") String secret,
      @Value("${kovil.turnstile.siteverify-url:" + DEFAULT_SITEVERIFY + "}") String siteverify,
      @Value("${kovil.turnstile.site-key:}") String siteKey,
      ObjectMapper json,
      IntegrationCredentials credentials) {
    if (secret == null || secret.isBlank()) {
      // Not fatal: the developer enters the key in the console. Sign-in fails closed until then.
      LOG.warn("kovil.turnstile.secret-key is blank: sign-in fails until the console key is set");
    }
    if (siteKey == null || siteKey.isBlank()) {
      LOG.warn("kovil.turnstile.site-key is blank: clients need the console site key");
    }
    this.envSecret = secret == null || secret.isBlank() ? null : secret;
    this.siteverify = URI.create(siteverify);
    this.http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    this.json = json;
    this.credentials = credentials;
  }

  private Optional<String> secret() {
    Optional<String> stored = credentials.secret(SECRET_KEY);
    return stored.isPresent() ? stored : Optional.ofNullable(envSecret);
  }

  @Override
  public void verify(String token, String ip) {
    if (token == null || token.isBlank()) {
      throw rejected("missing");
    }
    String secret = secret().orElseThrow(() -> rejected("unconfigured"));
    JsonNode body = siteverify(secret, token, ip);
    if (body == null || !body.path("success").asBoolean(false)) {
      throw rejected("invalid");
    }
  }

  @Override
  public String vendor() {
    return VENDOR;
  }

  @Override
  public boolean configured() {
    return credentials.enabled(VENDOR) && secret().isPresent();
  }

  /** Sends a dummy token: a good secret yields invalid-input-response, a bad one -secret. */
  @Override
  public ProbeResult probe() {
    Optional<String> secret = secret();
    if (secret.isEmpty() || !credentials.enabled(VENDOR)) {
      return ProbeResult.notConfigured();
    }
    JsonNode body = siteverify(secret.get(), PROBE_TOKEN, null);
    if (body == null) {
      return ProbeResult.unreachable();
    }
    for (JsonNode code : body.path("error-codes")) {
      if (BAD_SECRET.equals(code.asString(""))) {
        return ProbeResult.rejected();
      }
    }
    return ProbeResult.passed();
  }

  /** Parsed Siteverify body, or null on any transport, status or parse failure. */
  private JsonNode siteverify(String secret, String token, String ip) {
    HttpRequest request =
        HttpRequest.newBuilder(siteverify)
            .timeout(TIMEOUT)
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form(secret, token, ip)))
            .build();
    try {
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != HTTP_OK) {
        LOG.warn("turnstile.siteverify status={}", response.statusCode());
        return null;
      }
      return json.readTree(response.body());
    } catch (IOException | JacksonException e) {
      LOG.warn("turnstile.siteverify unavailable");
      return null;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return null;
    }
  }

  private static String form(String secret, String token, String ip) {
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
