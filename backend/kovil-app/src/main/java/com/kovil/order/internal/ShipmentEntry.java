package com.kovil.order.internal;

import com.kovil.order.api.WaybillCheck;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Waybill entry rules shared by every way a seller enters a tracking number (one group, one line,
 * and later the bulk upload): the carrier must be on the supported list and its tracking must know
 * the number before anything turns SHIPPED (BR-18).
 */
@Component
class ShipmentEntry {

  private final WaybillCheck check;

  ShipmentEntry(WaybillCheck check) {
    this.check = check;
  }

  /**
   * Stored code of the supported carrier the seller named, aliases such as {@code cj} included.
   *
   * @throws ApiException 422 {@link ErrorCode#CARRIER_UNSUPPORTED} for anything else
   */
  String carrier(String raw) {
    return check
        .carrierCode(raw)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    ErrorCode.CARRIER_UNSUPPORTED,
                    "carrierCode is not a supported carrier; see GET /v1/seller/carriers"));
  }

  /**
   * Refuses a waybill the carrier's tracking does not know.
   *
   * @param carrier a stored code from {@link #carrier(String)}
   * @throws ApiException 422 {@link ErrorCode#TRACKING_NOT_FOUND}, or 503 {@link
   *     ErrorCode#TRACKING_LOOKUP_UNAVAILABLE} when the lookup itself failed
   */
  void requireKnownWaybill(String carrier, String trackingNo) {
    switch (check.lookup(carrier, trackingNo)) {
      case FOUND -> {}
      case NOT_FOUND ->
          throw new ApiException(
              HttpStatus.UNPROCESSABLE_CONTENT,
              ErrorCode.TRACKING_NOT_FOUND,
              "Tracking number not found in the carrier's tracking");
      case UNAVAILABLE ->
          throw new ApiException(
              HttpStatus.SERVICE_UNAVAILABLE,
              ErrorCode.TRACKING_LOOKUP_UNAVAILABLE,
              "Carrier tracking is unavailable, try again later");
    }
  }
}
