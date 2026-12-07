package com.kovil.integration.toss;

import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.PaymentGatewayUnavailableException;
import com.kovil.payment.api.PaymentRejectedException;
import com.kovil.payment.api.RefundAccount;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Toss Payments adapter. Secret key is sent as Basic auth and never leaves this class. Test keys
 * only come from env. Webhook signature scheme is UNVERIFIED (03 §10.7, C4).
 */
@Component
class TossPaymentGateway implements PaymentGateway {

  private static final String IDEMPOTENCY_HEADER = "Idempotency-Key";
  private static final String NOT_FOUND_PREFIX = "NOT_FOUND";
  private static final String HMAC_ALGORITHM = "HmacSHA256";
  private static final String DEFAULT_REJECT_CODE = "TOSS_REJECTED";

  private final RestClient client;
  private final TossProperties properties;
  private final ObjectMapper json;
  private final String authorization;

  TossPaymentGateway(TossProperties properties, ObjectMapper json) {
    this.properties = properties;
    this.json = json;
    this.authorization = basicAuth(properties.secretKey());
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(properties.connectTimeout());
    factory.setReadTimeout(properties.readTimeout());
    this.client =
        RestClient.builder()
            .baseUrl(properties.baseUrl())
            .requestFactory(factory)
            .defaultHeader(HttpHeaders.AUTHORIZATION, authorization)
            .build();
  }

  @Override
  public GatewayPayment confirm(
      String paymentKey, UUID orderId, long amountKrw, UUID idempotencyKey) {
    ObjectNode body = json.createObjectNode();
    body.put("paymentKey", paymentKey);
    body.put("orderId", orderId.toString());
    body.put("amount", amountKrw);
    return send(
        client
            .post()
            .uri("/v1/payments/confirm")
            .header(IDEMPOTENCY_HEADER, idempotencyKey.toString())
            .contentType(MediaType.APPLICATION_JSON)
            .body(body));
  }

  @Override
  public GatewayPayment fetchByPaymentKey(String paymentKey) {
    return send(client.get().uri("/v1/payments/{key}", paymentKey));
  }

  @Override
  public Optional<GatewayPayment> fetchByOrderId(UUID orderId) {
    try {
      return Optional.of(send(client.get().uri("/v1/payments/orders/{id}", orderId)));
    } catch (PaymentRejectedException e) {
      if (e.code() != null && e.code().startsWith(NOT_FOUND_PREFIX)) {
        return Optional.empty();
      }
      throw e;
    }
  }

  @Override
  public GatewayPayment cancel(
      String paymentKey, String reason, long amountKrw, UUID idempotencyKey) {
    return cancel(paymentKey, reason, amountKrw, idempotencyKey, null);
  }

  @Override
  public GatewayPayment cancel(
      String paymentKey,
      String reason,
      long amountKrw,
      UUID idempotencyKey,
      RefundAccount refundAccount) {
    ObjectNode body = json.createObjectNode();
    body.put("cancelReason", reason);
    body.put("cancelAmount", amountKrw);
    if (refundAccount != null) {
      ObjectNode account = body.putObject("refundReceiveAccount");
      account.put("bank", refundAccount.bankCode());
      account.put("accountNumber", refundAccount.accountNumber());
      account.put("holderName", refundAccount.holderName());
    }
    return send(
        client
            .post()
            .uri("/v1/payments/{key}/cancel", paymentKey)
            .header(IDEMPOTENCY_HEADER, idempotencyKey.toString())
            .contentType(MediaType.APPLICATION_JSON)
            .body(body));
  }

  /**
   * UNVERIFIED: assumes base64(HMAC-SHA256(webhookSecret, rawBody)) in the header. Re-fetch by
   * paymentKey is the authoritative check either way. Fails closed when no secret is set.
   */
  @Override
  public boolean verifyWebhookSignature(byte[] rawBody, String signatureHeader) {
    if (signatureHeader == null || properties.webhookSecret().isEmpty()) {
      return false;
    }
    String expected = Base64.getEncoder().encodeToString(hmac(rawBody));
    return MessageDigest.isEqual(
        expected.getBytes(StandardCharsets.UTF_8),
        signatureHeader.trim().getBytes(StandardCharsets.UTF_8));
  }

  private GatewayPayment send(RestClient.RequestHeadersSpec<?> request) {
    JsonNode node;
    try {
      node =
          request
              .retrieve()
              .onStatus(HttpStatusCode::is4xxClientError, this::rejected)
              .body(JsonNode.class);
    } catch (ResourceAccessException | RestClientResponseException e) {
      throw new PaymentGatewayUnavailableException("Toss request failed", e);
    }
    if (node == null) {
      throw new PaymentGatewayUnavailableException("Toss returned an empty body", null);
    }
    return TossPayloadMapper.toPayment(node);
  }

  private void rejected(HttpRequest request, ClientHttpResponse response) throws IOException {
    JsonNode error = readErrorBody(response);
    String code = error.path("code").asString();
    String message = error.path("message").asString();
    throw new PaymentRejectedException(
        code.isEmpty() ? DEFAULT_REJECT_CODE : code,
        message.isEmpty() ? "Toss rejected the request" : message);
  }

  private JsonNode readErrorBody(ClientHttpResponse response) throws IOException {
    try {
      return json.readTree(response.getBody());
    } catch (RuntimeException e) {
      return json.createObjectNode();
    }
  }

  private byte[] hmac(byte[] rawBody) {
    try {
      Mac mac = Mac.getInstance(HMAC_ALGORITHM);
      mac.init(
          new SecretKeySpec(
              properties.webhookSecret().getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
      return mac.doFinal(rawBody);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("HMAC unavailable", e);
    }
  }

  private static String basicAuth(String secretKey) {
    String raw = secretKey + ":";
    return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
  }
}
