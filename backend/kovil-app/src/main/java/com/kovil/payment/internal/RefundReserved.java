package com.kovil.payment.internal;

import java.util.UUID;

/** Published inside the reserving transaction; the PG call happens only after that commits. */
record RefundReserved(UUID refundId) {}
