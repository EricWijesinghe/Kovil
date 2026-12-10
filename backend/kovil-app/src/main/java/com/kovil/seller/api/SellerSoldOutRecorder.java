package com.kovil.seller.api;

import java.util.UUID;

/** Port the order module calls, in the same transaction, when a seller marks a group sold out. */
public interface SellerSoldOutRecorder {

  /** Records the sold-out event and applies the 30-day sold-out rate rule (spec 2.13, S-31). */
  void record(long sellerId, UUID sellerOrderId, String reasonCode);
}
