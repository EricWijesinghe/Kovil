package com.kovil.seller.api;

/** Public seller identity block. businessNo is masked to its last four digits. */
public record SellerIdentityView(
    String name, String representative, String mailOrderNo, String businessNo, String contact) {}
