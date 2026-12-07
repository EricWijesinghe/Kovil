package com.kovil.integration.popbill.internal;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * LINKHUB session token exchange (HMAC-SHA256 over a canonical string). Token lives 30 minutes;
 * refreshed 1 minute early. UNVERIFIED against live credentials.
 */
@Component
@ConditionalOnProperty(name = "kovil.taxinvoice.provider", havingValue = "popbill")
class PopbillAuth {

  private static final String VERSION = "2.0";
  private static final String SCOPE_SERVICE = "110";
  private static final Duration REFRESH_MARGIN = Duration.ofMinutes(1);
  private static final DateTimeFormatter DATE =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC);

  private final PopbillProperties properties;
  private final RestClient auth;
  private final Clock clock;
  private String token;
  private Instant tokenExpiry = Instant.EPOCH;

  PopbillAuth(PopbillProperties properties, RestClient.Builder builder, Clock clock) {
    this.properties = properties;
    this.auth = builder.baseUrl(properties.authUrl()).build();
    this.clock = clock;
  }

  synchronized String bearer() {
    Instant now = clock.instant();
    if (token == null || now.isAfter(tokenExpiry.minus(REFRESH_MARGIN))) {
      requestToken(now);
    }
    return token;
  }

  private void requestToken(Instant now) {
    String path = "/POPBILL/Token";
    String body =
        "{\"access_id\":\""
            + properties.corpNum()
            + "\",\"scope\":[\""
            + SCOPE_SERVICE
            + "\",\"member\"]}";
    String date = DATE.format(now);
    String bodyDigest = sha256Base64(body.getBytes(StandardCharsets.UTF_8));
    String signature = sign("POST", bodyDigest, date, path);
    Map<?, ?> response =
        auth.post()
            .uri(path)
            .header(HttpHeaders.AUTHORIZATION, "LINKHUB " + properties.linkId() + " " + signature)
            .header("X-LH-Date", date)
            .header("X-LH-Version", VERSION)
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .retrieve()
            .body(Map.class);
    if (response == null || response.get("session_token") == null) {
      throw new IllegalStateException("popbill token response had no session_token");
    }
    token = String.valueOf(response.get("session_token"));
    tokenExpiry = Instant.parse(String.valueOf(response.get("expiration")));
  }

  private String sign(String method, String bodyDigest, String date, String uri) {
    String canonical = String.join("\n", method, bodyDigest, date, "", VERSION, uri);
    try {
      byte[] key = Base64.getDecoder().decode(properties.secretKey());
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(key, "HmacSHA256"));
      return Base64.getEncoder()
          .encodeToString(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
    } catch (java.security.GeneralSecurityException e) {
      throw new IllegalStateException("popbill signing failed", e);
    }
  }

  private static String sha256Base64(byte[] data) {
    try {
      return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(data));
    } catch (java.security.NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }
}
