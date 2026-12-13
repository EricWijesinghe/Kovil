package com.kovil.returns.internal;

import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnStatus;
import java.time.Instant;
import java.util.UUID;

/** Builds return_request rows for unit tests. */
final class ReturnTestRows {

  static final UUID ORDER = UUID.randomUUID();
  static final UUID SELLER_ORDER = UUID.randomUUID();
  static final UUID LINE = UUID.randomUUID();
  static final long BUYER = 11L;
  static final long SELLER = 22L;

  private ReturnTestRows() {}

  static ReturnRow row(UUID id, ReturnKind kind, ReturnStatus status, Instant receivedAt) {
    return new ReturnRow(
        id,
        ORDER,
        SELLER_ORDER,
        LINE,
        BUYER,
        SELLER,
        kind,
        ReturnReason.DEFECTIVE,
        1,
        kind == ReturnKind.EXCHANGE ? 5L : null,
        status,
        null,
        null,
        null,
        null,
        Instant.EPOCH,
        null,
        null,
        null,
        null,
        null,
        "",
        receivedAt);
  }
}
