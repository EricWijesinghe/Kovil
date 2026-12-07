package com.kovil.integration.toss;

import com.kovil.payment.api.GatewayPayment;
import java.time.OffsetDateTime;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Maps Toss JSON to the payment port model. Unknown Toss method labels map to null. */
final class TossPayloadMapper {

  private TossPayloadMapper() {}

  static GatewayPayment toPayment(JsonNode node) {
    String approvedAt = node.path("approvedAt").asString();
    return new GatewayPayment(
        node.path("paymentKey").asString(),
        UUID.fromString(node.path("orderId").asString()),
        node.path("status").asString(),
        node.path("totalAmount").asLong(),
        mapMethod(node.path("method").asString()),
        approvedAt.isEmpty() ? null : OffsetDateTime.parse(approvedAt).toInstant());
  }

  // shortcut: Toss method labels (Korean) from memory, unverified; unknown => null => CARD in
  // response
  static String mapMethod(String raw) {
    return switch (raw) {
      case "카드" -> "CARD";
      case "간편결제" -> "EASY_PAY";
      case "가상계좌" -> "VBANK";
      default -> null;
    };
  }
}
