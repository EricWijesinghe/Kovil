package com.kovil.order.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.order.api.CollectionHoldSql;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BR-22: staff release of a delivered-without-pickup hold once the seller has explained. Until then
 * automatic 구매확정 and settlement release skip the order ({@link CollectionHoldSql}).
 */
@Service
public class CollectionHoldService {

  static final int NOTE_MAX_LENGTH = 500;
  private static final String ACTION = "order.collection_hold.released";
  private static final String TARGET_TYPE = "seller_order";

  private final JdbcClient jdbc;
  private final AuditWriter audit;
  private final Clock clock;

  CollectionHoldService(JdbcClient jdbc, AuditWriter audit, Clock clock) {
    this.jdbc = jdbc;
    this.audit = audit;
    this.clock = clock;
  }

  /** Releases the hold; 404 when the seller order is not currently held. */
  @Transactional
  public void release(Actor actor, UUID sellerOrderId, String note) {
    String text = note == null ? "" : note.strip();
    if (text.isEmpty() || text.length() > NOTE_MAX_LENGTH) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          ErrorCode.VALIDATION_FAILED,
          "A release note of 1-500 characters is required");
    }
    int updated =
        jdbc.sql(
                "UPDATE seller_orders SET collection_hold_released_at = :now,"
                    + " collection_hold_released_by = :actor, collection_hold_note = :note,"
                    + " updated_at = now(), version = version + 1"
                    + " WHERE id = :id AND status = 'DELIVERED' AND "
                    + CollectionHoldSql.held("seller_orders.id"))
            .param("now", Timestamp.from(clock.instant()))
            .param("actor", actor.userId())
            .param("note", text)
            .param("id", sellerOrderId)
            .update();
    if (updated == 0) {
      throw new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "No held order");
    }
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            ACTION,
            TARGET_TYPE,
            sellerOrderId.toString(),
            null,
            null,
            null));
  }
}
