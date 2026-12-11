package com.kovil.notify.internal;

import com.kovil.notify.api.TemplateKey;
import java.util.EnumMap;
import java.util.Map;

/** Versioned copy per locale. Unknown locales fall back to English. Placeholders are {name}. */
final class TemplateCatalog {

  static final String FALLBACK_LANGUAGE = "en";

  private static final Map<String, Map<TemplateKey, Template>> CATALOG =
      Map.of("ko", korean(), "en", english());

  record Template(String title, String body) {}

  record Rendered(String title, String body) {}

  private TemplateCatalog() {}

  static Rendered render(TemplateKey key, String locale, Map<String, String> variables) {
    String language = language(locale);
    Template template = lookup(key, language);
    Map<String, String> vars = localized(variables, language);
    return new Rendered(fill(template.title(), vars), fill(template.body(), vars));
  }

  /**
   * Variables named {@code name.<lang>} resolve to {@code name} for the reader's language, falling
   * back to English. Plain variables pass through unchanged.
   */
  static Map<String, String> localized(Map<String, String> variables, String language) {
    Map<String, String> out = new java.util.HashMap<>();
    variables.forEach((k, v) -> out.putIfAbsent(k, v));
    variables.forEach((k, v) -> putSuffixed(out, k, v, language));
    variables.forEach((k, v) -> putSuffixed(out, k, v, FALLBACK_LANGUAGE));
    return out;
  }

  private static void putSuffixed(Map<String, String> out, String key, String value, String lang) {
    int dot = key.lastIndexOf('.');
    if (dot > 0 && key.substring(dot + 1).equals(lang)) {
      out.putIfAbsent(key.substring(0, dot), value);
    }
  }

  private static Template lookup(TemplateKey key, String language) {
    Map<TemplateKey, Template> set = CATALOG.getOrDefault(language, CATALOG.get(FALLBACK_LANGUAGE));
    return set.get(key);
  }

  static String language(String locale) {
    if (locale == null || locale.isBlank()) {
      return FALLBACK_LANGUAGE;
    }
    return locale.split("-")[0].toLowerCase(java.util.Locale.ROOT);
  }

  static String fill(String text, Map<String, String> variables) {
    String out = text;
    for (Map.Entry<String, String> entry : variables.entrySet()) {
      out = out.replace("{" + entry.getKey() + "}", entry.getValue());
    }
    return out;
  }

  private static Map<TemplateKey, Template> korean() {
    EnumMap<TemplateKey, Template> map = new EnumMap<>(TemplateKey.class);
    map.put(TemplateKey.ORDER_PLACED, new Template("주문이 접수되었습니다", "주문번호 {orderNo}"));
    map.put(
        TemplateKey.SELLER_NEW_ORDER,
        new Template(
            "새 주문이 들어왔습니다", "주문 {orderNo} · {product} {option}\n발송 기한 {deadline}까지 주문 확인해 주세요"));
    map.put(
        TemplateKey.SELLER_SHIP_DEADLINE,
        new Template(
            "발송 기한이 하루 남았습니다", "주문 {orderNo} · {product}\n발송 기한 {deadline}까지 운송장을 등록해 주세요"));
    map.put(
        TemplateKey.FEE_RATE_NOTICE,
        new Template("수수료 변경 예고", "{date}부터 수수료율이 {rate}로 변경됩니다. 그 전 주문은 기존 수수료율로 정산됩니다"));
    map.put(TemplateKey.ORDER_RECEIPT, new Template("결제 영수증", "주문 {orderNo} 결제 영수증입니다 ({method})"));
    map.put(
        TemplateKey.PAYMENT_CONFIRMED, new Template("결제가 완료되었습니다", "주문 {orderNo} 결제 금액 {amount}원"));
    map.put(
        TemplateKey.ORDER_SHIPPED, new Template("상품이 발송되었습니다", "주문 {orderNo} 운송장 {trackingNo}"));
    map.put(TemplateKey.ORDER_DELIVERED, new Template("배송이 완료되었습니다", "주문 {orderNo} 배송이 완료되었습니다"));
    map.put(
        TemplateKey.PURCHASE_AUTO_CONFIRMED,
        new Template("구매가 자동 확정되었습니다", "주문 {orderNo} 구매가 자동 확정되었습니다. 교환·반품은 어렵습니다"));
    map.put(
        TemplateKey.PRICE_PROTECTION_AVAILABLE,
        new Template("가격이 내려갔습니다", "구매하신 상품 {productId}의 가격이 내려갔습니다. 차액을 적립금으로 받으실 수 있습니다"));
    map.put(
        TemplateKey.WISHLIST_PRICE_DROP,
        new Template("찜한 상품의 가격이 내려갔습니다", "찜한 상품이 {percent}% 할인되었습니다"));
    map.put(TemplateKey.MARKETING_NOTICE, new Template("[광고] {headline}", "{body}\n수신거부: 설정 > 알림"));
    map.put(TemplateKey.RESTOCK_ALERT, new Template("재입고 알림", "{body} 상품이 다시 입고되었습니다"));
    map.put(TemplateKey.REFUND_COMPLETED, new Template("환불이 완료되었습니다", "환불 금액 {amount}원이 처리되었습니다"));
    map.put(
        TemplateKey.SHIPPING_DELAYED,
        new Template("배송이 지연되고 있습니다", "주문 {orderNo}의 발송이 지연되고 있습니다. 채팅으로 판매자에게 문의할 수 있습니다"));
    map.put(
        TemplateKey.EXCHANGE_SHIPPED,
        new Template("교환 상품이 발송되었습니다", "교환 주문 {orderNo} 운송장 {trackingNo}"));
    map.put(
        TemplateKey.QNA_ANSWERED,
        new Template("문의에 답변이 달렸습니다", "{productTitle} 상품 문의에 판매자가 답변했습니다"));
    map.put(
        TemplateKey.VIRTUAL_ACCOUNT_REMINDER,
        new Template("입금 기한이 얼마 남지 않았습니다", "주문 {orderNo} 가상계좌 입금이 아직 확인되지 않았습니다. 금액 {amount}원"));
    map.put(
        TemplateKey.REFUND_CERTIFICATE,
        new Template("취소 확인서가 재발송되었습니다", "주문 {orderNo} 취소 승인번호 {approvalNo}, 환불 금액 {amount}원"));
    map.put(
        TemplateKey.CHAT_ESCALATED, new Template("판매자 답변이 늦어지고 있어요", "채팅 문의를 코빌이 판매자에게 확인하고 있어요"));
    map.put(
        TemplateKey.PRODUCT_TAKEN_DOWN,
        new Template(
            "[코빌] 상품 삭제 안내", "「{productTitle}」 상품이 삭제되었습니다. 사유: {reasonKo}. 고쳐서 다시 등록할 수 있어요"));
    map.put(
        TemplateKey.COMMISSION_CHANGED,
        new Template("[코빌] 판매 수수료 변경 안내", "판매 수수료가 {rate}%로 변경됩니다. 적용일: {effectiveFrom}"));
    map.put(
        TemplateKey.PAYMENT_FEE_CHANGED,
        new Template(
            "[코빌] 결제 수수료 변경 안내",
            "{method} 결제 수수료가 {rate}%로 변경됩니다. 적용일: {effectiveFrom}. 적용일 이전 주문은 기존 요율로 정산돼요"));
    return Map.copyOf(map);
  }

  private static Map<TemplateKey, Template> english() {
    EnumMap<TemplateKey, Template> map = new EnumMap<>(TemplateKey.class);
    map.put(TemplateKey.ORDER_PLACED, new Template("Order received", "Order {orderNo}"));
    map.put(
        TemplateKey.SELLER_NEW_ORDER,
        new Template(
            "New order",
            "Order {orderNo} · {product} {option}\nShip by {deadline}, please confirm"));
    map.put(
        TemplateKey.SELLER_SHIP_DEADLINE,
        new Template(
            "Shipping deadline is tomorrow",
            "Order {orderNo} · {product}\nEnter the tracking number by {deadline}"));
    map.put(
        TemplateKey.FEE_RATE_NOTICE,
        new Template(
            "Commission rate change notice",
            "The fee rate changes to {rate} from {date}. Orders placed before that date keep the current rate"));
    map.put(
        TemplateKey.ORDER_RECEIPT,
        new Template("Payment receipt", "Receipt for order {orderNo}, paid by {method}"));
    map.put(
        TemplateKey.PAYMENT_CONFIRMED,
        new Template("Payment confirmed", "Order {orderNo}: {amount} KRW paid"));
    map.put(
        TemplateKey.ORDER_SHIPPED,
        new Template("Your order has shipped", "Order {orderNo}, tracking {trackingNo}"));
    map.put(
        TemplateKey.ORDER_DELIVERED,
        new Template("Your order was delivered", "Order {orderNo} has been delivered"));
    map.put(
        TemplateKey.PURCHASE_AUTO_CONFIRMED,
        new Template(
            "Your purchase was confirmed",
            "Order {orderNo} was confirmed automatically 7 days after delivery. Exchanges and returns are no longer possible"));
    map.put(
        TemplateKey.PRICE_PROTECTION_AVAILABLE,
        new Template(
            "A price you paid has dropped",
            "Product {productId} is cheaper now. Claim the difference as credit within 7 days"));
    map.put(
        TemplateKey.WISHLIST_PRICE_DROP,
        new Template("A wishlisted item is on sale", "It is now {percent}% off"));
    map.put(
        TemplateKey.MARKETING_NOTICE,
        new Template("[Ad] {headline}", "{body}\nUnsubscribe: Settings > Notifications"));
    map.put(TemplateKey.RESTOCK_ALERT, new Template("Back in stock", "{body} is back in stock"));
    map.put(
        TemplateKey.REFUND_COMPLETED,
        new Template("Your refund is complete", "{amount} KRW has been refunded"));
    map.put(
        TemplateKey.SHIPPING_DELAYED,
        new Template(
            "Your order shipment is delayed",
            "Order {orderNo} has not shipped yet. You can message the seller in chat"));
    map.put(
        TemplateKey.EXCHANGE_SHIPPED,
        new Template(
            "Your exchange item has shipped", "Exchange order {orderNo}, tracking {trackingNo}"));
    map.put(
        TemplateKey.QNA_ANSWERED,
        new Template(
            "Your question was answered", "{productTitle}: the seller replied to your question"));
    map.put(
        TemplateKey.VIRTUAL_ACCOUNT_REMINDER,
        new Template(
            "Deposit still pending",
            "Order {orderNo}: no deposit yet for your {amount} KRW virtual account"));
    map.put(
        TemplateKey.REFUND_CERTIFICATE,
        new Template(
            "Your cancellation certificate was resent",
            "Order {orderNo}: cancel approval no. {approvalNo}, refunded {amount} KRW"));
    map.put(
        TemplateKey.CHAT_ESCALATED,
        new Template(
            "The seller has not replied yet", "Kovil is contacting the seller about your chat"));
    map.put(
        TemplateKey.PRODUCT_TAKEN_DOWN,
        new Template(
            "[Kovil] Product removed",
            "\"{productTitle}\" was removed. Reason: {reasonEn}. You can fix it and register again"));
    map.put(
        TemplateKey.COMMISSION_CHANGED,
        new Template(
            "[Kovil] Sales commission change",
            "Your sales commission changes to {rate}%. Effective: {effectiveFrom}"));
    map.put(
        TemplateKey.PAYMENT_FEE_CHANGED,
        new Template(
            "[Kovil] Payment fee change",
            "The {method} payment fee changes to {rate}%. Effective: {effectiveFrom}. Orders before that date keep the previous rate."));
    return Map.copyOf(map);
  }
}
