package com.kovil.seller.api;

/** Seller module events consumed by other modules. Published inside the penalty transaction. */
public final class SellerEvents {

  private SellerEvents() {}

  /** A warning was recorded; {@code cumulative} counts every warning the seller has. */
  public record WarningIssued(long sellerId, int cumulative) {}
}
