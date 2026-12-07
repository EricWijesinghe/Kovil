package com.kovil.payment.api;

import java.util.Optional;
import java.util.UUID;

/** Port to the PG. Implemented by integration.toss; the secret key stays behind this boundary. */
public interface PaymentGateway {

  GatewayPayment confirm(String paymentKey, UUID orderId, long amountKrw, UUID idempotencyKey);

  GatewayPayment fetchByPaymentKey(String paymentKey);

  Optional<GatewayPayment> fetchByOrderId(UUID orderId);

  GatewayPayment cancel(String paymentKey, String reason, long amountKrw, UUID idempotencyKey);

  boolean verifyWebhookSignature(byte[] rawBody, String signatureHeader);
}
