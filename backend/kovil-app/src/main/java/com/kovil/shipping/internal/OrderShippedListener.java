package com.kovil.shipping.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.order.api.OrderEvents.OrderShipped;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.shipping.api.ShipmentApi;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Starts carrier tracking when a seller marks its group shipped. Runs in the ship transaction, so
 * an unsupported carrier rolls the shipment back and returns 422 to the seller.
 */
@Component
class OrderShippedListener {

  private final ShipmentApi shipments;

  OrderShippedListener(ShipmentApi shipments) {
    this.shipments = shipments;
  }

  @EventListener
  void onOrderShipped(OrderShipped event) {
    shipments.register(event.sellerOrderId(), carrierOf(event.carrierCode()), event.trackingNo());
  }

  private static CarrierCode carrierOf(String code) {
    return CarrierCode.parse(code)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    ErrorCode.CARRIER_UNSUPPORTED,
                    "carrierCode is not a supported carrier"));
  }
}
