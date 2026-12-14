package com.kovil.returns.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnStatus;
import java.time.Instant;
import java.util.UUID;

/** A return_request row. */
record ReturnRow(
    UUID id,
    UUID orderId,
    UUID sellerOrderId,
    UUID orderLineId,
    long buyerId,
    long sellerId,
    ReturnKind kind,
    ReturnReason reason,
    int qty,
    Long exchangeSkuId,
    ReturnStatus status,
    CarrierCode pickupCarrier,
    String pickupTrackingNo,
    Long refundAmountKrw,
    UUID replacementLineId,
    Instant requestedAt,
    byte[] refundAccountEnc,
    String rejectReason,
    Instant helpRequestedAt,
    String returnAddress,
    Long returnFeeKrw,
    String reasonNote,
    /** When the item arrived back at the seller (RECEIVED); starts the BR-30 auto refund clock. */
    Instant receivedAt) {}
