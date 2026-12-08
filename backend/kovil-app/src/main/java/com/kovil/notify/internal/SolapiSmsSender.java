package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.system.api.IntegrationCredentials;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** SOLAPI SMS for Korean (+82) phone numbers. Uses HMAC-SHA256 request signing. */
@Component
@Profile("!local")
class SolapiSmsSender {

  static final URI ENDPOINT = URI.create("https://api.solapi.com/messages/v4/send");
  private static final String KR_PREFIX = "+82";
  private static final Duration TIMEOUT = Duration.ofSeconds(5);
  private static final int SALT_BYTES = 16;
  private static final SecureRandom RANDOM = new SecureRandom();

  private final HttpClient http;
  private final Clock clock;
  private static final String API_KEY = "integrations.solapi.api_key";
  private static final String API_SECRET = "integrations.solapi.api_secret";

  private final IntegrationCredentials credentials;
  private final String envApiKey;
  private final String envApiSecret;

  SolapiSmsSender(
      HttpClient http,
      Clock clock,
      IntegrationCredentials credentials,
      @Value("${kovil.notify.sms.solapi.api-key:}") String envApiKey,
      @Value("${kovil.notify.sms.solapi.api-secret:}") String envApiSecret) {
    this.http = http;
    this.clock = clock;
    this.credentials = credentials;
    this.envApiKey = envApiKey;
    this.envApiSecret = envApiSecret;
  }

  /** Control-center keys first, env second. Throws when SOLAPI is disabled or incomplete. */
  private String[] keys() {
    String apiKey = credentials.secret(API_KEY).orElse(envApiKey);
    String apiSecret = credentials.secret(API_SECRET).orElse(envApiSecret);
    if (!credentials.enabled("solapi") || apiKey.isBlank() || apiSecret.isBlank()) {
      throw new DeliveryException("provider not configured");
    }
    return new String[] {apiKey, apiSecret};
  }

  /** Destination is E.164 (+82...). Throws {@link DeliveryException} on any failure. */
  void send(String e164, String text) {
    String body = body(domestic(e164), text);
    HttpRequest request =
        HttpRequest.newBuilder(ENDPOINT)
            .timeout(TIMEOUT)
            .header("Content-Type", "application/json")
            .header("Authorization", authorization(keys()))
            .POST(BodyPublishers.ofString(body))
            .build();
    try {
      HttpResponse<String> response = http.send(request, BodyHandlers.ofString());
      if (response.statusCode() / 100 != 2) {
        throw new DeliveryException("solapi: status " + response.statusCode());
      }
    } catch (IOException e) {
      throw new DeliveryException("solapi: " + e.getClass().getSimpleName());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new DeliveryException("solapi: interrupted");
    }
  }

  /** "+821012345678" to "01012345678". Anything not Korean is rejected. */
  static String domestic(String e164) {
    if (!e164.startsWith(KR_PREFIX)) {
      throw new DeliveryException("solapi: non-KR destination");
    }
    return "0" + e164.substring(KR_PREFIX.length());
  }

  private static String body(String to, String text) {
    return "{\"message\":{\"to\":" + jsonString(to) + ",\"text\":" + jsonString(text) + "}}";
  }

  private static String jsonString(String value) {
    return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }

  private String authorization(String[] keys) {
    String date = Instant.now(clock).truncatedTo(ChronoUnit.SECONDS).toString();
    byte[] saltBytes = new byte[SALT_BYTES];
    RANDOM.nextBytes(saltBytes);
    String salt = HexFormat.of().formatHex(saltBytes);
    return "HMAC-SHA256 apiKey="
        + keys[0]
        + ", date="
        + date
        + ", salt="
        + salt
        + ", signature="
        + hmacHex(keys[1], date + salt);
  }

  private static String hmacHex(String secret, String message) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      return HexFormat.of().formatHex(mac.doFinal(message.getBytes(StandardCharsets.UTF_8)));
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("hmac unavailable", e);
    }
  }
}
