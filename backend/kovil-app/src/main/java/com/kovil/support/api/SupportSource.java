package com.kovil.support.api;

/**
 * Where a ticket was opened from. ORDER needs an order id, PRODUCT a product id, GENERAL neither.
 */
public enum SupportSource {
  ORDER,
  PRODUCT,
  GENERAL
}
