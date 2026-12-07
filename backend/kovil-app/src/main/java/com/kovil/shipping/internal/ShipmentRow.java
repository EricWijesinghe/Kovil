package com.kovil.shipping.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import java.util.UUID;

/** A waybill claimed for one poll. */
record ShipmentRow(
    UUID id, UUID sellerOrderId, CarrierCode carrier, String trackingNo, int pollFailures) {}
