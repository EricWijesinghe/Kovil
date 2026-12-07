package com.kovil.shipping.api;

import java.util.UUID;

/** Result of the buyer 구매확정 call: how many seller orders this call moved to PURCHASE_CONFIRMED. */
public record PurchaseConfirmation(UUID orderId, int confirmedSellerOrders) {}
