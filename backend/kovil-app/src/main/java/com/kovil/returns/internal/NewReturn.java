package com.kovil.returns.internal;

import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import java.util.UUID;

/** Validated input for one return_request insert. */
record NewReturn(
    UUID id,
    ReturnLine line,
    long buyerId,
    ReturnKind kind,
    ReturnReason reason,
    String note,
    int qty,
    Long exchangeVariantId,
    byte[] refundAccountEnc) {}
