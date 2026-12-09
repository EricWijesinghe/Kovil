package com.kovil.seller.api;

import java.util.Optional;

/** Read port: the seller's return address, shown to the buyer once a return is approved. */
public interface SellerReturnAddressQuery {

  Optional<String> returnAddressOf(long sellerId);
}
