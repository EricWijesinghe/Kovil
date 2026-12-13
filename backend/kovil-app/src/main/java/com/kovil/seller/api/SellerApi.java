package com.kovil.seller.api;

import java.util.Optional;

/** Port other modules use to ask about sellers. Implemented inside the seller module. */
public interface SellerApi {

  /**
   * True when the user holds an approved seller profile (the SELLER grant is requested separately).
   */
  boolean isApprovedSeller(long userId);

  /** Shop name for list views, without decrypting identity fields. */
  Optional<String> shopNameOf(long userId);

  /**
   * Seller identity fields shown on product pages (E-Commerce Act art. 20), masked where required.
   */
  Optional<SellerIdentityView> identityOf(long userId);

  /**
   * Return address and fee from the seller's store settings. Empty when the store is not set up.
   */
  Optional<SellerReturnTerms> returnTermsOf(long userId);
}
