package com.kovil.order.api;

/** Invoice-monitor categories (spec 2.13, A-14). */
public enum TrackingAnomalyType {
  /** Paid order with no tracking number past the dispatch deadline. */
  MISSING_ENTRY,
  /** Invoice entered 48 hours or more ago with no carrier collection record. */
  NOT_COLLECTED_48H,
  /** Shipment reported delivered without a collection record. */
  DELIVERED_NO_COLLECTION,
  /** Same tracking number used by more than one seller order. */
  DUPLICATE_TRACKING
}
