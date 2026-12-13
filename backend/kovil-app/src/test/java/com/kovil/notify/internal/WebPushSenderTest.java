package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.notify.api.DeliveryException;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class WebPushSenderTest {

  private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-14T00:00:00Z"), ZoneOffset.UTC);

  @Test
  void onlyHttpsEndpointsOnKnownPushServicesAreAllowed() {
    assertThat(WebPushSender.allowedEndpoint("https://fcm.googleapis.com/fcm/send/abc")).isTrue();
    assertThat(WebPushSender.allowedEndpoint("https://web.push.apple.com/QH1")).isTrue();
    assertThat(
            WebPushSender.allowedEndpoint("https://updates.push.services.mozilla.com/wpush/v2/x"))
        .isTrue();
    assertThat(WebPushSender.allowedEndpoint("http://fcm.googleapis.com/x")).isFalse();
    assertThat(WebPushSender.allowedEndpoint("https://evil.example/fcm.googleapis.com")).isFalse();
    assertThat(WebPushSender.allowedEndpoint("https://push.apple.com.evil.example/x")).isFalse();
    assertThat(WebPushSender.allowedEndpoint("https://user@fcm.googleapis.com/x")).isFalse();
    assertThat(WebPushSender.allowedEndpoint("not a url")).isFalse();
    assertThat(WebPushSender.allowedEndpoint("https://fcm.googleapis.com:6379/x")).isFalse();
    assertThat(WebPushSender.allowedEndpoint("https://fcm.googleapis.com:443/x")).isTrue();
  }

  @Test
  void isOffWithoutVapidKeys() {
    WebPushSender sender = new WebPushSender(RestClient.builder(), CLOCK, "", "", "mailto:x@y.z");

    assertThat(sender.enabled()).isFalse();
    assertThat(sender.applicationServerKey()).isEmpty();
    assertThatThrownBy(() -> sender.send("https://fcm.googleapis.com/x", "a", "b", "{}"))
        .isInstanceOf(DeliveryException.class);
  }

  @Test
  void vapidTokenIsAnEs256JwtForTheEndpointOrigin() throws Exception {
    KeyPair vapid = WebPushCrypto.newKeyPair();
    String publicKey =
        B64.encodeToString(WebPushCrypto.encodePoint((ECPublicKey) vapid.getPublic()));
    String privateKey = B64.encodeToString(scalar((ECPrivateKey) vapid.getPrivate()));
    WebPushSender sender =
        new WebPushSender(
            RestClient.builder(), CLOCK, publicKey, privateKey, "mailto:ops@kovil.test");

    String aud = WebPushSender.audience("https://fcm.googleapis.com/fcm/send/abc");
    String jwt = sender.vapidToken(aud);

    String[] parts = jwt.split("\\.");
    String claims = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
    assertThat(aud).isEqualTo("https://fcm.googleapis.com");
    assertThat(claims)
        .contains("\"aud\":\"https://fcm.googleapis.com\"")
        .contains("\"sub\":\"mailto:ops@kovil.test\"");
    Signature verify = Signature.getInstance("SHA256withECDSAinP1363Format");
    verify.initVerify(vapid.getPublic());
    verify.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
    assertThat(verify.verify(Base64.getUrlDecoder().decode(parts[2]))).isTrue();
  }

  private static byte[] scalar(ECPrivateKey key) {
    byte[] raw = key.getS().toByteArray();
    byte[] out = new byte[32];
    int start = Math.max(0, raw.length - 32);
    System.arraycopy(raw, start, out, 32 - (raw.length - start), raw.length - start);
    return out;
  }
}
