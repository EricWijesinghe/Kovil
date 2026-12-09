package com.kovil.seller.internal;

import java.util.ArrayList;
import java.util.List;

/** Open items that block a seller from leaving the platform (S-35). Any non-zero count blocks. */
record OpenItems(long orders, long claims, long settlementHolds) {

  boolean clear() {
    return orders == 0 && claims == 0 && settlementHolds == 0;
  }

  /** Human-readable list of the open kinds, for the 409 detail. Only meaningful when blocked. */
  String summary() {
    List<String> parts = new ArrayList<>();
    if (orders > 0) {
      parts.add(orders + " open orders");
    }
    if (claims > 0) {
      parts.add(claims + " open claims");
    }
    if (settlementHolds > 0) {
      parts.add(settlementHolds + " settlement holds");
    }
    return "Withdrawal is not allowed yet: " + String.join(", ", parts) + " still open";
  }
}
