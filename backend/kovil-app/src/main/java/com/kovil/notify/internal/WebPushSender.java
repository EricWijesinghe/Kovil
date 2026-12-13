package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.Signature;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Sends Web Push messages to installed-PWA subscriptions (RFC 8030/8291/8292). VAPID keys come from
 * config/env (kovil.notify.webpush.*), never from code; without them web push is off and the
 * channel chain falls through to email. Endpoints must be https on a known browser push service (no
 * SSRF).
 */
@Component
class WebPushSender {

  /** Outcome of one send: GONE means the subscription expired and should be revoked. */
  enum Result {
    SENT,
    GONE
  }

  static final List<String> PUSH_HOSTS =
      List.of(
          "fcm.googleapis.com",
          "updates.push.services.mozilla.com",
          ".push.apple.com",
          ".notify.windows.com");

  private static final Duration TOKEN_TTL = Duration.ofHours(12);
  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
  private static final Duration READ_TIMEOUT = Duration.ofSeconds(5);
  private static final int HTTPS_PORT = 443;
  private static final String TTL_SECONDS = "86400";
  private static final Base64.Encoder B64URL = Base64.getUrlEncoder().withoutPadding();
  private static final Base64.Decoder B64URL_IN = Base64.getUrlDecoder();

  private final RestClient http;
  private final Clock clock;
  private final String publicKey;
  private final String privateKey;
  private final String subject;

  WebPushSender(
      RestClient.Builder builder,
      Clock clock,
      @Value("${kovil.notify.webpush.vapid-public-key:}") String publicKey,
      @Value("${kovil.notify.webpush.vapid-private-key:}") String privateKey,
      @Value("${kovil.notify.webpush.subject:mailto:support@kovilstyle.com}") String subject) {
    // Never follow redirects: the host whitelist must hold for every hop. Short timeouts keep a
    // slow
    // push service from stalling the notify worker.
    JdkClientHttpRequestFactory factory =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(CONNECT_TIMEOUT)
                .build());
    factory.setReadTimeout(READ_TIMEOUT);
    this.http = builder.requestFactory(factory).build();
    this.clock = clock;
    this.publicKey = publicKey.trim();
    this.privateKey = privateKey.trim();
    this.subject = subject;
  }

  boolean enabled() {
    return !publicKey.isEmpty() && !privateKey.isEmpty();
  }

  /** The VAPID application server key browsers need to subscribe; empty when web push is off. */
  Optional<String> applicationServerKey() {
    return enabled() ? Optional.of(publicKey) : Optional.empty();
  }

  static boolean allowedEndpoint(String endpoint) {
    URI uri;
    try {
      uri = URI.create(endpoint);
    } catch (IllegalArgumentException e) {
      return false;
    }
    String host = uri.getHost();
    int port = uri.getPort();
    if (!"https".equals(uri.getScheme())
        || host == null
        || uri.getUserInfo() != null
        || (port != -1 && port != HTTPS_PORT)) {
      return false;
    }
    String h = host.toLowerCase(java.util.Locale.ROOT);
    return PUSH_HOSTS.stream().anyMatch(a -> a.startsWith(".") ? h.endsWith(a) : h.equals(a));
  }

  Result send(String endpoint, String p256dh, String auth, String json) {
    if (!enabled()) {
      throw new DeliveryException("web push not configured");
    }
    if (!allowedEndpoint(endpoint)) {
      return Result.GONE;
    }
    byte[] body;
    String jwt;
    try {
      body =
          WebPushCrypto.encrypt(
              json.getBytes(StandardCharsets.UTF_8),
              B64URL_IN.decode(p256dh),
              B64URL_IN.decode(auth));
    } catch (GeneralSecurityException | IllegalArgumentException e) {
      // The browser gave keys that are not a valid P-256 point: this subscription can never work.
      return Result.GONE;
    }
    try {
      jwt = vapidToken(audience(endpoint));
    } catch (GeneralSecurityException | IllegalArgumentException e) {
      // Our VAPID key is broken: fail the send but keep every subscription.
      throw new DeliveryException("web push VAPID key unusable: " + e.getClass().getSimpleName());
    }
    try {
      HttpStatusCode status =
          http.post()
              .uri(URI.create(endpoint))
              .header("TTL", TTL_SECONDS)
              .header("Content-Encoding", "aes128gcm")
              .header("Content-Type", "application/octet-stream")
              .header("Authorization", "vapid t=" + jwt + ", k=" + publicKey)
              .body(body)
              .retrieve()
              .onStatus(s -> true, (req, res) -> {})
              .toBodilessEntity()
              .getStatusCode();
      if (status.value() == 404 || status.value() == 410) {
        return Result.GONE;
      }
      if (!status.is2xxSuccessful()) {
        throw new DeliveryException("web push rejected: " + status.value());
      }
      return Result.SENT;
    } catch (RestClientException e) {
      throw new DeliveryException("web push failed: " + e.getClass().getSimpleName());
    }
  }

  static String audience(String endpoint) {
    URI uri = URI.create(endpoint);
    return uri.getScheme() + "://" + uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
  }

  String vapidToken(String audience) throws GeneralSecurityException {
    long exp = clock.instant().plus(TOKEN_TTL).getEpochSecond();
    String header = b64("{\"typ\":\"JWT\",\"alg\":\"ES256\"}");
    String claims =
        b64("{\"aud\":\"" + audience + "\",\"exp\":" + exp + ",\"sub\":\"" + subject + "\"}");
    String signingInput = header + "." + claims;
    PrivateKey key = WebPushCrypto.privateKey(B64URL_IN.decode(privateKey));
    Signature es256 = Signature.getInstance("SHA256withECDSAinP1363Format");
    es256.initSign(key);
    es256.update(signingInput.getBytes(StandardCharsets.US_ASCII));
    return signingInput + "." + B64URL.encodeToString(es256.sign());
  }

  private static String b64(String json) {
    return B64URL.encodeToString(json.getBytes(StandardCharsets.UTF_8));
  }
}
