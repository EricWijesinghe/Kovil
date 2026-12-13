package com.kovil.catalog.api;

/** Read port: product counts for the seller center home, scoped to one seller. */
public interface SellerProductCountQuery {

  /**
   * Products an admin took down (status TAKEN_DOWN): exactly the rows the seller's deleted-products
   * list shows.
   */
  long takenDownCount(long sellerId);
}
