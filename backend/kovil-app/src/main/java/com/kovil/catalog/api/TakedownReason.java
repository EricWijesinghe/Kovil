package com.kovil.catalog.api;

/** Staff-selected reason for taking a live product down. OTHER requires a free-text memo. */
public enum TakedownReason {
  FALSE_CLAIM,
  MISSING_LABEL,
  PROHIBITED_ITEM,
  IMAGE_THEFT,
  PRICING_ERROR,
  OTHER
}
