package com.kovil.supportassist.internal;

import java.util.regex.Pattern;

/** Routes order-status questions to the caller's own orders. Everything else goes to FAQ search. */
final class IntentClassifier {

  private static final Pattern ORDER_STATUS =
      Pattern.compile(
          "(?i)주문|배송|택배|order|shipping|delivery|tracking|track|status", Pattern.UNICODE_CASE);

  private IntentClassifier() {}

  static boolean isOrderStatus(String text) {
    return ORDER_STATUS.matcher(text).find();
  }
}
