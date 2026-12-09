package com.kovil.settlement.api;

import java.time.Instant;
import java.util.List;

/**
 * A sales commission or payment fee rate was saved. Published in the change transaction; notify
 * sends each listed seller a service notice. {@code scope} is "DEFAULT", "CATEGORY:&lt;id&gt;" or a
 * payment method name.
 */
public record FeeRateChanged(
    String scope, int rateBp, Instant effectiveFrom, List<Long> sellerUserIds) {

  public FeeRateChanged {
    sellerUserIds = List.copyOf(sellerUserIds);
  }
}
