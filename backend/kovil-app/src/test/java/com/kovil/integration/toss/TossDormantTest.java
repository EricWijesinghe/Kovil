package com.kovil.integration.toss;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.payment.api.PaymentGatewayUnavailableException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

/** Unset Toss is dormant; a stored key is mode-checked and webhooks verify against it. */
class TossDormantTest {

  private static final String SECRET = "integrations.toss.secret_key";

  @Test
  void toss_withoutAnyKey_refusesBeforeCallingOut() {
    TossPaymentGateway gateway = tossGateway(new FakeIntegrationCredentials(), "");

    assertThatThrownBy(() -> gateway.fetchByOrderId(UUID.randomUUID()))
        .isInstanceOf(PaymentGatewayUnavailableException.class)
        .hasMessage("Toss is not configured");
  }

  @Test
  void toss_storedKeyMustMatchMode() {
    TossPaymentGateway gateway =
        tossGateway(new FakeIntegrationCredentials().secret(SECRET, "live_sk_abcd"), "");

    assertThatThrownBy(() -> gateway.fetchByOrderId(UUID.randomUUID()))
        .isInstanceOf(PaymentGatewayUnavailableException.class)
        .hasMessage("Toss key does not match mode");
  }

  @Test
  void toss_webhookVerifiesAgainstStoredSecret() throws Exception {
    byte[] body = "{\"eventType\":\"PAYMENT_STATUS_CHANGED\"}".getBytes();
    String signature = hmacBase64("db-webhook", body);
    TossPaymentGateway gateway =
        tossGateway(
            new FakeIntegrationCredentials()
                .secret("integrations.toss.webhook_secret", "db-webhook"),
            "");

    assertThat(gateway.verifyWebhookSignature(body, signature)).isTrue();
    assertThat(gateway.verifyWebhookSignature(body, "forged")).isFalse();
  }

  private static TossPaymentGateway tossGateway(FakeIntegrationCredentials creds, String envKey) {
    TossProperties props =
        new TossProperties("https://api.tosspayments.com", envKey, "", null, null);
    return new TossPaymentGateway(props, new TossCredentials(creds, props), new ObjectMapper());
  }

  private static String hmacBase64(String secret, byte[] body) throws Exception {
    javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
    mac.init(new javax.crypto.spec.SecretKeySpec(secret.getBytes(), "HmacSHA256"));
    return java.util.Base64.getEncoder().encodeToString(mac.doFinal(body));
  }
}
