package com.kovil.notify.internal;

import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;

/** Maps queued notify templates onto inbox kinds and in-app deep links. */
final class InboxLinks {

  private static final String ORDERS = "/orders";
  private static final String HOME = "/";

  private InboxLinks() {}

  static InboxKind kindFor(TemplateKey key) {
    return key == TemplateKey.MARKETING_NOTICE ? InboxKind.DEAL : InboxKind.ORDER;
  }

  static String deepLink(TemplateKey key, Map<String, String> variables) {
    String orderNo = variables.get("orderNo");
    if (key == TemplateKey.MARKETING_NOTICE) {
      return HOME;
    }
    return orderNo == null ? ORDERS : ORDERS + "/" + orderNo;
  }
}
