package com.kovil.seller.api;

import java.time.Instant;

/**
 * Read port: how many order groups a seller received since a point in time (sold-out denominator).
 */
public interface SellerSalesCounter {

  long groupsSince(long sellerId, Instant since);
}
