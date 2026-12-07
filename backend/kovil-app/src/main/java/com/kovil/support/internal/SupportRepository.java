package com.kovil.support.internal;

import com.kovil.shared.id.Ids;
import com.kovil.support.api.SupportAuthorSide;
import com.kovil.support.api.SupportCategory;
import com.kovil.support.api.SupportSource;
import com.kovil.support.api.SupportStatus;
import com.kovil.support.internal.SupportRows.AttachmentRow;
import com.kovil.support.internal.SupportRows.MessageRow;
import com.kovil.support.internal.SupportRows.TicketRow;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to support_case, support_case_message and support_case_attachment. */
@Repository
class SupportRepository {

  private static final String TICKET_SELECT =
      """
      SELECT t.id, t.requester_id, ru.public_id AS requester_public_id, t.source, t.category,
             t.subject, t.order_id, p.public_id AS product_public_id, t.status, t.assignee_id,
             au.public_id AS assignee_public_id, t.first_response_due_at, t.resolution_due_at,
             t.first_responded_at, t.resolved_at, t.created_at, t.updated_at
      FROM support_case t
      JOIN users ru ON ru.id = t.requester_id
      LEFT JOIN users au ON au.id = t.assignee_id
      LEFT JOIN products p ON p.id = t.product_id
      """;

  private final JdbcClient jdbc;

  SupportRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Ticket only if it belongs to the requester. Empty for anyone else. */
  Optional<TicketRow> findForRequester(UUID id, long requesterId) {
    return jdbc.sql(TICKET_SELECT + " WHERE t.id = :id AND t.requester_id = :requester")
        .param("id", id)
        .param("requester", requesterId)
        .query(SupportRepository::mapTicket)
        .optional();
  }

  Optional<TicketRow> find(UUID id) {
    return jdbc.sql(TICKET_SELECT + " WHERE t.id = :id")
        .param("id", id)
        .query(SupportRepository::mapTicket)
        .optional();
  }

  List<TicketRow> listForRequester(long requesterId, int limit) {
    return jdbc.sql(
            TICKET_SELECT
                + " WHERE t.requester_id = :requester"
                + " ORDER BY t.created_at DESC, t.id DESC LIMIT :limit")
        .param("requester", requesterId)
        .param("limit", limit)
        .query(SupportRepository::mapTicket)
        .list();
  }

  /** Staff queue, most urgent first. Null filters are ignored. */
  List<TicketRow> queue(SupportStatus status, Long assigneeId, int limit) {
    return jdbc.sql(
            TICKET_SELECT
                + """
                WHERE (CAST(:status AS TEXT) IS NULL OR t.status = CAST(:status AS TEXT))
                  AND (CAST(:assignee AS BIGINT) IS NULL
                       OR t.assignee_id = CAST(:assignee AS BIGINT))
                ORDER BY t.first_response_due_at ASC, t.id ASC LIMIT :limit
                """)
        .param("status", status == null ? null : status.name())
        .param("assignee", assigneeId)
        .param("limit", limit)
        .query(SupportRepository::mapTicket)
        .list();
  }

  void insertTicket(
      UUID id,
      long requesterId,
      SupportSource source,
      SupportCategory category,
      String subject,
      UUID orderId,
      Long productId,
      Instant firstResponseDue,
      Instant resolutionDue,
      Instant now) {
    jdbc.sql(
            """
            INSERT INTO support_case (id, requester_id, source, category, subject, order_id,
                product_id, status, first_response_due_at, resolution_due_at, created_at,
                updated_at)
            VALUES (:id, :requester, :source, :category, :subject, :order, :product, 'OPEN',
                :frDue, :resDue, :now, :now)
            """)
        .param("id", id)
        .param("requester", requesterId)
        .param("source", source.name())
        .param("category", category.name())
        .param("subject", subject)
        .param("order", orderId)
        .param("product", productId)
        .param("frDue", ts(firstResponseDue))
        .param("resDue", ts(resolutionDue))
        .param("now", ts(now))
        .update();
  }

  /** Long numeric product id of a public product id, empty if unknown. */
  Optional<Long> productIdByPublicId(UUID publicId) {
    return jdbc.sql("SELECT id FROM products WHERE public_id = :pid")
        .param("pid", publicId)
        .query((rs, n) -> rs.getLong("id"))
        .optional();
  }

  /** Order public id if the order belongs to the buyer. Empty for anything else. */
  Optional<UUID> ownedOrderId(long buyerId, UUID orderId) {
    return jdbc.sql("SELECT id FROM orders WHERE id = :id AND buyer_id = :buyer")
        .param("id", orderId)
        .param("buyer", buyerId)
        .query((rs, n) -> rs.getObject("id", UUID.class))
        .optional();
  }

  /** Writes one message and its attachment keys. Returns the new message id. */
  UUID insertMessage(
      UUID ticketId,
      long authorId,
      SupportAuthorSide side,
      String body,
      List<String> objectKeys,
      Instant now) {
    UUID id = Ids.newUuidV7();
    jdbc.sql(
            """
            INSERT INTO support_case_message (id, ticket_id, author_id, author_side, body, created_at)
            VALUES (:id, :ticket, :author, :side, :body, :now)
            """)
        .param("id", id)
        .param("ticket", ticketId)
        .param("author", authorId)
        .param("side", side.name())
        .param("body", body)
        .param("now", ts(now))
        .update();
    objectKeys.forEach(key -> insertAttachment(id, key, now));
    return id;
  }

  void insertAttachment(UUID messageId, String objectKey, Instant now) {
    jdbc.sql(
            """
            INSERT INTO support_case_attachment (id, message_id, object_key, created_at)
            VALUES (:id, :message, :key, :now)
            """)
        .param("id", Ids.newUuidV7())
        .param("message", messageId)
        .param("key", objectKey)
        .param("now", ts(now))
        .update();
  }

  List<MessageRow> messages(UUID ticketId) {
    return jdbc.sql(
            """
            SELECT id, ticket_id, author_side, body, created_at FROM support_case_message
            WHERE ticket_id = :ticket ORDER BY created_at, id
            """)
        .param("ticket", ticketId)
        .query(
            (rs, n) ->
                new MessageRow(
                    rs.getObject("id", UUID.class),
                    rs.getObject("ticket_id", UUID.class),
                    SupportAuthorSide.valueOf(rs.getString("author_side")),
                    rs.getString("body"),
                    instant(rs, "created_at")))
        .list();
  }

  List<AttachmentRow> attachments(UUID ticketId) {
    return jdbc.sql(
            """
            SELECT a.message_id, a.object_key FROM support_case_attachment a
            JOIN support_case_message m ON m.id = a.message_id
            WHERE m.ticket_id = :ticket ORDER BY a.created_at, a.id
            """)
        .param("ticket", ticketId)
        .query(
            (rs, n) ->
                new AttachmentRow(
                    rs.getObject("message_id", UUID.class), rs.getString("object_key")))
        .list();
  }

  void updateState(
      UUID id, SupportStatus status, Instant firstRespondedAt, Instant resolvedAt, Instant now) {
    jdbc.sql(
            """
            UPDATE support_case
            SET status = :status,
                first_responded_at = COALESCE(first_responded_at, CAST(:frAt AS TIMESTAMPTZ)),
                resolved_at = CAST(:resolvedAt AS TIMESTAMPTZ),
                updated_at = :now
            WHERE id = :id
            """)
        .param("id", id)
        .param("status", status.name())
        .param("frAt", ts(firstRespondedAt))
        .param("resolvedAt", ts(resolvedAt))
        .param("now", ts(now))
        .update();
  }

  void updateAssignee(UUID id, Long assigneeId, Instant now) {
    jdbc.sql("UPDATE support_case SET assignee_id = :assignee, updated_at = :now WHERE id = :id")
        .param("id", id)
        .param("assignee", assigneeId)
        .param("now", ts(now))
        .update();
  }

  static Timestamp ts(Instant instant) {
    return instant == null ? null : Timestamp.from(instant);
  }

  private static TicketRow mapTicket(ResultSet rs, int n) throws SQLException {
    return new TicketRow(
        rs.getObject("id", UUID.class),
        rs.getLong("requester_id"),
        rs.getObject("requester_public_id", UUID.class),
        SupportSource.valueOf(rs.getString("source")),
        SupportCategory.valueOf(rs.getString("category")),
        rs.getString("subject"),
        rs.getObject("order_id", UUID.class),
        rs.getObject("product_public_id", UUID.class),
        SupportStatus.valueOf(rs.getString("status")),
        nullableLong(rs, "assignee_id"),
        rs.getObject("assignee_public_id", UUID.class),
        instant(rs, "first_response_due_at"),
        instant(rs, "resolution_due_at"),
        instant(rs, "first_responded_at"),
        instant(rs, "resolved_at"),
        instant(rs, "created_at"),
        instant(rs, "updated_at"));
  }

  private static Long nullableLong(ResultSet rs, String column) throws SQLException {
    long value = rs.getLong(column);
    return rs.wasNull() ? null : value;
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp ts = rs.getTimestamp(column);
    return ts == null ? null : ts.toInstant();
  }
}
