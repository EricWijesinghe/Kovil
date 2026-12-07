package com.kovil.integration.carrier.api;

/** Vendor-neutral tracking status. Vendor codes are mapped to these inside each adapter. */
public enum CarrierStatus {
  IN_TRANSIT,
  OUT_FOR_DELIVERY,
  DELIVERED,
  EXCEPTION
}
