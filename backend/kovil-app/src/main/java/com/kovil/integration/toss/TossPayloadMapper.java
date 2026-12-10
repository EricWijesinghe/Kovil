package com.kovil.integration.toss;

import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.VirtualAccount;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Maps Toss JSON to the payment port model. Unknown Toss method labels map to null. */
final class TossPayloadMapper {

  /** Toss card company codes (reference: card company code table). Overseas networks included. */
  private static final Map<String, String> CARD_ISSUERS =
      Map.ofEntries(
          Map.entry("3K", "기업 BC"),
          Map.entry("46", "광주은행"),
          Map.entry("71", "롯데카드"),
          Map.entry("30", "한국산업은행"),
          Map.entry("31", "BC카드"),
          Map.entry("51", "삼성카드"),
          Map.entry("38", "새마을금고"),
          Map.entry("41", "신한카드"),
          Map.entry("62", "신협"),
          Map.entry("36", "씨티카드"),
          Map.entry("33", "우리카드"),
          Map.entry("37", "우체국예금보험"),
          Map.entry("39", "저축은행중앙회"),
          Map.entry("35", "전북은행"),
          Map.entry("42", "제주은행"),
          Map.entry("15", "카카오뱅크"),
          Map.entry("3A", "케이뱅크"),
          Map.entry("24", "토스뱅크"),
          Map.entry("21", "하나카드"),
          Map.entry("61", "현대카드"),
          Map.entry("11", "KB국민카드"),
          Map.entry("91", "NH농협카드"),
          Map.entry("34", "Sh수협은행"),
          Map.entry("6D", "다이너스 클럽"),
          Map.entry("4M", "Mastercard"),
          Map.entry("3C", "UnionPay"),
          Map.entry("7A", "American Express"),
          Map.entry("4J", "JCB"),
          Map.entry("4V", "VISA"));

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
   * Card brand from card.issuerCode (Toss two-character issuer code, see the Toss card company code
   * table). Null for an unknown or absent code.
   */
  static String cardBrand(JsonNode node) {
    return CARD_ISSUERS.get(node.path("card").path("issuerCode").asString());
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
