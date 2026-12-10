package com.kovil.integration.toss;

import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.VirtualAccount;
import java.time.OffsetDateTime;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Maps Toss JSON to the payment port model. Unknown Toss method labels map to null. */
final class TossPayloadMapper {

  private static final int CARD_BRAND_MAX = 32;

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
        cancelApprovalNo(node),
        cardBrand(node),
        cardLast4(node));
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

  /**
   * Card company as Toss sends it. Only the brand is kept; null when absent or implausibly long.
   */
  static String cardBrand(JsonNode node) {
    String company = node.path("card").path("company").asString();
    return company.isEmpty() || company.length() > CARD_BRAND_MAX ? null : company;
  }

  /** Last four digits of the masked card number. Null unless the tail is exactly four digits. */
  static String cardLast4(JsonNode node) {
    String number = node.path("card").path("number").asString();
    if (number.length() < 4) {
      return null;
    }
    String tail = number.substring(number.length() - 4);
    return tail.chars().allMatch(c -> c >= '0' && c <= '9') ? tail : null;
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
