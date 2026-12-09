package com.kovil.support.api;

public enum SupportCategory {
  ORDER,
  DELIVERY,
  RETURN_EXCHANGE,
  PAYMENT,
  PRODUCT,
  ACCOUNT,
  OTHER,
  /** Seller silent on an order before purchase confirmation. Needs an ORDER source. */
  SELLER_NO_RESPONSE
}
