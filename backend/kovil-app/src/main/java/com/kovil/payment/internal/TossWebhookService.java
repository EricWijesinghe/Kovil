package com.kovil.payment.internal;

import com.kovil.payment.api.PaymentGateway;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Webhook intake: verify, store raw, dedupe, then re-fetch from Toss. Replays of a finished
 * delivery return 200 without touching state. Unfinished deliveries are re-processed.
 */
@Service
public class TossWebhookService {

  static final String PROVIDER_EVENT_TYPE_FIELD = "eventType";

  private final PaymentGateway gateway;
  private final WebhookInboxRepository inbox;
  private final PaymentReconciler reconciler;
  private final ObjectMapper json;

  TossWebhookService(
      PaymentGateway gateway,
      WebhookInboxRepository inbox,
      PaymentReconciler reconciler,
      ObjectMapper json) {
    this.gateway = gateway;
    this.inbox = inbox;
    this.reconciler = reconciler;
    this.json = json;
  }

  public void receive(byte[] rawBody, String signatureHeader) {
    if (!gateway.verifyWebhookSignature(rawBody, signatureHeader)) {
      throw new ApiException(
          HttpStatus.UNAUTHORIZED,
          PaymentErrors.WEBHOOK_SIGNATURE_INVALID,
          "webhook signature mismatch");
    }
    JsonNode root = parse(rawBody);
    String eventType = root.path(PROVIDER_EVENT_TYPE_FIELD).asString();
    JsonNode data = root.path("data");
    String paymentKey = data.path("paymentKey").asString();
    if (eventType.isBlank() || paymentKey.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          ErrorCode.VALIDATION_FAILED,
          "webhook missing event or paymentKey");
    }
    String dedupeKey =
        paymentKey + "|" + data.path("status").asString() + "|" + root.path("createdAt").asString();
    if (!inbox.claim(Ids.newUuidV7(), dedupeKey, eventType, rawBody)) {
      return;
    }
    reconciler.syncByPaymentKey(paymentKey);
    inbox.markProcessed(dedupeKey);
  }

  private JsonNode parse(byte[] rawBody) {
    try {
      return json.readTree(rawBody);
    } catch (JacksonException e) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "malformed webhook body");
    }
  }
}
