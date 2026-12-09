package com.kovil.order.api;

/**
 * Checks a waybill with the carrier before the seller order is marked shipped. Implemented by the
 * shipping module so that order does not depend on the carrier integration directly.
 */
public interface WaybillLookup {

  Verdict verify(String carrierCode, String trackingNo);

  enum Verdict {
    OK,
    UNKNOWN_CARRIER,
    LOOKUP_FAILED
  }
}
