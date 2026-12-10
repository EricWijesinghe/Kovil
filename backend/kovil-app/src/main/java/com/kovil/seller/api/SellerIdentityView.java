package com.kovil.seller.api;

/**
 * Public seller identity block (E-Commerce Act art. 13/20). businessNo is masked like other reg
 * numbers; address is the road address plus detail, empty when not on file.
 */
public record SellerIdentityView(
    String name,
    String representative,
    String mailOrderNo,
    String businessNo,
    String contact,
    String phone,
    String address) {}
