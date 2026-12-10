package com.kovil.integration.toss;

import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.VirtualAccount;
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
        approvedAt.isEmpty() ? null : OffsetDateTime.parse(approvedAt).toInstant(),
        easyPayProvider(node),
        virtualAccount(node),
        nonEmpty(node.path("receipt").path("url").asString()),
        nonEmpty(node.path("cashReceipt").path("receiptUrl").asString()),
        cancelApprovalNo(node));
  }

  /**
   * Approval number of the latest cancel on the payment, null before any cancel. shortcut: Toss
   * cancelTransactionKey stands in for the approval no. until a sandbox cancel confirms the field.
   */
  static String cancelApprovalNo(JsonNode node) {
    JsonNode cancels = node.path("cancels");
    if (!cancels.isArray() || cancels.isEmpty()) {
      return null;
    }
    return nonEmpty(cancels.get(cancels.size() - 1).path("transactionKey").asString());
  }

  private static String nonEmpty(String value) {
    return value.isEmpty() ? null : value;
  }

  /** Easy-pay provider label as Toss sends it (e.g. the Toss Pay name). Null for other methods. */
  static String easyPayProvider(JsonNode node) {
    String provider = node.path("easyPay").path("provider").asString();
    return provider.isEmpty() ? null : provider;
  }

  /** Issued account for a VBANK payment; null when Toss sent no account number. */
  static VirtualAccount virtualAccount(JsonNode node) {
    JsonNode va = node.path("virtualAccount");
    String number = va.path("accountNumber").asString();
    if (number.isEmpty()) {
      return null;
    }
    String dueDate = va.path("dueDate").asString();
    return new VirtualAccount(
        va.path("bankCode").asString(),
        number,
        dueDate.isEmpty() ? null : OffsetDateTime.parse(dueDate).toInstant());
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
