package com.kovil.shipping.api;

/**
 * Pre-save carrier lookup for one waybill. {@code result} is FOUND, NOT_FOUND or UNAVAILABLE;
 * {@code carrierCode} is the canonical code the ship call will store.
 */
public record WaybillCheckResult(String carrierCode, String trackingNo, String result) {}
