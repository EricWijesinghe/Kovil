package com.kovil.order.api;

/** Why a seller sold an order out. Stored in seller_sold_out.reason_code (V10100). */
public enum SoldOutReason {
  STOCK_SHORTAGE,
  RESTOCK_DELAY,
  DEFECTIVE,
  OTHER
}
