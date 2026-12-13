package com.kovil.shipping.api;

import java.util.regex.Pattern;

/** Waybill number format accepted for tracking (openapi ShipmentRequest.trackingNo). */
public final class TrackingNumbers {

  private static final Pattern FORMAT = Pattern.compile("^[A-Za-z0-9-]{4,40}$");

  private TrackingNumbers() {}

  public static boolean isValid(String trackingNo) {
    return trackingNo != null && FORMAT.matcher(trackingNo).matches();
  }
}
