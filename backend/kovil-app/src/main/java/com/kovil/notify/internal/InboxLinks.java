package com.kovil.notify.internal;

import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;

/** Maps queued notify templates onto inbox kinds and in-app deep links. */
final class InboxLinks {

  private static final String ORDERS = "/orders";
  private static final String HOME = "/";
  private static final String PRODUCT = "/product/";

  private InboxLinks() {}

  static InboxKind kindFor(TemplateKey key) {
    return switch (key) {
      case MARKETING_NOTICE, WISHLIST_PRICE_DROP, RESTOCK_ALERT -> InboxKind.DEAL;
      case REFUND_COMPLETED -> InboxKind.REFUND;
      default -> InboxKind.ORDER;
    };
  }

  static String deepLink(TemplateKey key, Map<String, String> variables) {
    String orderNo = variables.get("orderNo");
    if (key == TemplateKey.MARKETING_NOTICE) {
      return HOME;
    }
    if (key == TemplateKey.PRODUCT_TAKEN_DOWN) {
      return "/(seller)/products/deleted/" + variables.get("productId");
    }
    if (key == TemplateKey.WISHLIST_PRICE_DROP) {
      return InboxDealLink.forDeal(variables.get("productId"), variables.get("percent"));
    }
    if (key == TemplateKey.RESTOCK_ALERT) {
      return PRODUCT + variables.get("productId");
    }
    return orderNo == null ? ORDERS : ORDERS + "/" + orderNo;
  }
}
