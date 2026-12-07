package com.kovil.shipping.api;

import com.kovil.integration.carrier.api.CarrierCode;
import java.util.List;
import java.util.UUID;

/**
 * Facade for the order module. Wire OrderShipped to {@link #register} from the order side; the
 * event class lives in P3 (order), so this module does not import it.
 */
public interface ShipmentApi {

  /**
   * Starts tracking a waybill. Replaying the same carrier and tracking number is a no-op.
   *
   * @throws IllegalArgumentException when the seller order does not exist
   * @throws com.kovil.shared.web.ApiException when the tracking number format is invalid
   */
  void register(UUID sellerOrderId, CarrierCode carrier, String trackingNo);

  /**
   * Waybills of one order, scoped to its buyer.
   *
   * @throws com.kovil.shared.web.ApiException 404 when the order is not the buyer's
   */
  List<ShipmentView> listForOrder(long buyerId, UUID orderId);
}
