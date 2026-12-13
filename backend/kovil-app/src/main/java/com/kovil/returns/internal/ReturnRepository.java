package com.kovil.returns.internal;

import com.kovil.integration.carrier.api.CarrierCode;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.id.Ids;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to return_request, return_photo and the order rows a return reads. */
@Repository
class ReturnRepository {

  private static final String RETURN_COLUMNS =
      """
      r.id, r.order_id, r.seller_order_id, r.order_line_id, r.buyer_id, r.seller_id, r.kind,
      r.reason_code, r.qty, r.exchange_sku_id, r.status, r.pickup_carrier_code,
      r.pickup_tracking_no, r.refund_amount_krw, r.replacement_line_id, r.requested_at,
      r.refund_account_enc, r.reject_reason, r.help_requested_at, r.return_address,
      r.return_fee_krw, r.reason_note, r.received_at
      """;

  private final JdbcClient jdbc;

  ReturnRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** The line only if it belongs to an order of this buyer. Empty for anything else. */
  Optional<ReturnLine> findOwnedLine(long buyerId, UUID orderId, UUID lineId) {
    return jdbc.sql(
            """
            SELECT ol.id, ol.order_id, ol.seller_order_id, so.seller_id,
                   so.status AS seller_status, so.delivered_at, ol.sku_id, pv.product_id,
                   ol.unit_price_krw, ol.qty
            FROM order_lines ol
            JOIN orders o ON o.id = ol.order_id
            JOIN seller_orders so ON so.id = ol.seller_order_id
            JOIN product_variant pv ON pv.id = ol.sku_id
            WHERE ol.id = :line AND ol.order_id = :order AND o.buyer_id = :buyer
            """)
        .param("line", lineId)
        .param("order", orderId)
        .param("buyer", buyerId)
        .query(ReturnRepository::mapLine)
        .optional();
  }

  Optional<VariantRef> findVariant(UUID variantPublicId) {
    return jdbc.sql("SELECT id, product_id FROM product_variant WHERE public_id = :pid")
        .param("pid", variantPublicId)
        .query((rs, n) -> new VariantRef(rs.getLong("id"), rs.getLong("product_id")))
        .optional();
  }

  void insert(NewReturn n) {
    jdbc.sql(
            """
            INSERT INTO return_request (id, order_id, seller_order_id, order_line_id, buyer_id,
              seller_id, kind, reason_code, reason_note, qty, exchange_sku_id, status,
              refund_account_enc)
            VALUES (:id, :order, :so, :line, :buyer, :seller, :kind, :reason, :note, :qty,
              :exchange, 'REQUESTED', CAST(:acc AS BYTEA))
            """)
        .param("id", n.id())
        .param("order", n.line().orderId())
        .param("so", n.line().sellerOrderId())
        .param("line", n.line().id())
        .param("buyer", n.buyerId())
        .param("seller", n.line().sellerId())
        .param("kind", n.kind().name())
        .param("reason", n.reason().name())
        .param("note", n.note() == null ? "" : n.note())
        .param("qty", n.qty())
        .param("exchange", n.exchangeVariantId())
        .param("acc", n.refundAccountEnc())
        .update();
  }

  void insertPhotos(UUID returnId, List<UUID> mediaIds) {
    for (int i = 0; i < mediaIds.size(); i++) {
      jdbc.sql(
              "INSERT INTO return_photo (return_id, position, media_id) VALUES (:id, :pos, :media)")
          .param("id", returnId)
          .param("pos", i + 1)
          .param("media", mediaIds.get(i))
          .update();
    }
  }

  Optional<ReturnRow> findForBuyer(UUID id, long buyerId) {
    return jdbc.sql(
            "SELECT "
                + RETURN_COLUMNS
                + " FROM return_request r WHERE r.id = :id AND r.buyer_id = :buyer")
        .param("id", id)
        .param("buyer", buyerId)
        .query(ReturnRepository::map)
        .optional();
  }

  List<ReturnRow> listForOrderBuyer(UUID orderId, long buyerId) {
    return jdbc.sql(
            "SELECT "
                + RETURN_COLUMNS
                + " FROM return_request r WHERE r.order_id = :order AND r.buyer_id = :buyer"
                + " ORDER BY r.requested_at DESC")
        .param("order", orderId)
        .param("buyer", buyerId)
        .query(ReturnRepository::map)
        .list();
  }

  /** Order-side facts a pickup copy needs. The return row alone does not carry them. */
  record PickupSource(
      UUID addressId,
      long shippingKrw,
      String carrierCode,
      String trackingNo,
      String reasonNote,
      String productTitle,
      String size,
      String color,
      int qty) {}

  /** Pickup facts for a return of this seller. Another seller's id matches nothing. */
  Optional<PickupSource> pickupSource(UUID id, long sellerId) {
    return jdbc.sql(
            """
            SELECT o.address_id, o.shipping_krw, so.carrier_code, so.tracking_no,
                   r.reason_note, ol.product_title, ol.size, ol.color, r.qty
            FROM return_request r
            JOIN orders o ON o.id = r.order_id
            JOIN seller_orders so ON so.id = r.seller_order_id
            JOIN order_lines ol ON ol.id = r.order_line_id
            WHERE r.id = :id AND r.seller_id = :seller
            """)
        .param("id", id)
        .param("seller", sellerId)
        .query(
            (rs, n) ->
                new PickupSource(
                    rs.getObject("address_id", UUID.class),
                    rs.getLong("shipping_krw"),
                    rs.getString("carrier_code"),
                    rs.getString("tracking_no"),
                    rs.getString("reason_note"),
                    rs.getString("product_title"),
                    rs.getString("size"),
                    rs.getString("color"),
                    rs.getInt("qty")))
        .optional();
  }

  /** Row lock for a seller decision. Another seller's id matches nothing. */
  Optional<ReturnRow> lockForSeller(UUID id, long sellerId) {
    return jdbc.sql(
            "SELECT "
                + RETURN_COLUMNS
                + " FROM return_request r WHERE r.id = :id AND r.seller_id = :seller FOR UPDATE")
        .param("id", id)
        .param("seller", sellerId)
        .query(ReturnRepository::map)
        .optional();
  }

  List<ReturnRow> listForSeller(long sellerId, ReturnStatus status, int limit) {
    return jdbc.sql(
            """
            SELECT %s FROM return_request r
            WHERE r.seller_id = :seller
              AND (CAST(:status AS TEXT) IS NULL OR r.status = CAST(:status AS TEXT))
            ORDER BY r.requested_at DESC
            LIMIT :limit
            """
                .formatted(RETURN_COLUMNS))
        .param("seller", sellerId)
        .param("status", status == null ? null : status.name())
        .param("limit", limit)
        .query(ReturnRepository::map)
        .list();
  }

  /** Staff read by id. No seller or buyer scoping. */
  Optional<ReturnRow> findById(UUID id) {
    return jdbc.sql("SELECT " + RETURN_COLUMNS + " FROM return_request r WHERE r.id = :id")
        .param("id", id)
        .query(ReturnRepository::map)
        .optional();
  }

  /** Photos attached to one return (detail view). */
  int photoCount(UUID returnId) {
    return jdbc.sql("SELECT count(*) FROM return_photo WHERE return_id = :id")
        .param("id", returnId)
        .query(Integer.class)
        .single();
  }

  /** Staff list with optional status and kind filters, newest first. */
  List<ReturnRow> listForAdmin(ReturnStatus status, ReturnKind kind, boolean helpOnly, int limit) {
    return jdbc.sql(
            """
            SELECT %s FROM return_request r
            WHERE (CAST(:status AS TEXT) IS NULL OR r.status = CAST(:status AS TEXT))
              AND (CAST(:kind AS TEXT) IS NULL OR r.kind = CAST(:kind AS TEXT))
              AND (NOT CAST(:helpOnly AS BOOLEAN) OR r.help_requested_at IS NOT NULL)
            ORDER BY r.requested_at DESC, r.id DESC
            LIMIT :limit
            """
                .formatted(RETURN_COLUMNS))
        .param("status", status == null ? null : status.name())
        .param("kind", kind == null ? null : kind.name())
        .param("helpOnly", helpOnly)
        .param("limit", limit)
        .query(ReturnRepository::map)
        .list();
  }

  void update(UUID id, ReturnUpdate u) {
    jdbc.sql(
            """
            UPDATE return_request SET
              status = :status,
              reject_reason = COALESCE(:reject, reject_reason),
              pickup_carrier_code = COALESCE(:carrier, pickup_carrier_code),
              pickup_tracking_no = COALESCE(:tracking, pickup_tracking_no),
              inspection_note = COALESCE(:note, inspection_note),
              refund_amount_krw = COALESCE(:refund, refund_amount_krw),
              replacement_line_id = COALESCE(:replacement, replacement_line_id),
              return_address = COALESCE(:returnAddress, return_address),
              return_fee_krw = COALESCE(:returnFee, return_fee_krw),
              updated_at = now(), version = version + 1
            WHERE id = :id
            """)
        .param("id", id)
        .param("status", u.status().name())
        .param("reject", u.rejectReason())
        .param("carrier", u.pickupCarrier() == null ? null : u.pickupCarrier().name())
        .param("tracking", u.pickupTrackingNo())
        .param("note", u.inspectionNote())
        .param("refund", u.refundAmountKrw())
        .param("replacement", u.replacementLineId())
        .param("returnAddress", u.returnAddress())
        .param("returnFee", u.returnFeeKrw())
        .update();
  }

  /** SKU and ordered quantity of a line, for the full-return checks. */
  record LineFact(long skuId, int qty) {}

  LineFact lineFact(UUID orderLineId) {
    return jdbc.sql("SELECT sku_id, qty FROM order_lines WHERE id = :id")
        .param("id", orderLineId)
        .query((rs, n) -> new LineFact(rs.getLong("sku_id"), rs.getInt("qty")))
        .single();
  }

  /** Copies the original line onto the replacement variant (same product, same price). */
  UUID insertReplacementLine(UUID originalLineId, long variantId, int qty) {
    UUID id = Ids.newUuidV7();
    jdbc.sql(
            """
            INSERT INTO order_lines (id, order_id, seller_order_id, sku_id, sku_public_id,
              product_title, size, color, qty, unit_price_krw, line_total_krw)
            SELECT :id, ol.order_id, ol.seller_order_id, pv.id, pv.public_id,
                   ol.product_title, pv.size, pv.color, :qty, ol.unit_price_krw,
                   ol.unit_price_krw * :qty
            FROM order_lines ol, product_variant pv
            WHERE ol.id = :line AND pv.id = :variant
            """)
        .param("id", id)
        .param("line", originalLineId)
        .param("variant", variantId)
        .param("qty", qty)
        .update();
    return id;
  }

  private static ReturnLine mapLine(ResultSet rs, int rowNum) throws SQLException {
    return new ReturnLine(
        rs.getObject("id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getObject("seller_order_id", UUID.class),
        rs.getLong("seller_id"),
        rs.getString("seller_status"),
        instant(rs, "delivered_at"),
        rs.getLong("sku_id"),
        rs.getLong("product_id"),
        rs.getLong("unit_price_krw"),
        rs.getInt("qty"));
  }

  static ReturnRow map(ResultSet rs, int rowNum) throws SQLException {
    String carrier = rs.getString("pickup_carrier_code");
    return new ReturnRow(
        rs.getObject("id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getObject("seller_order_id", UUID.class),
        rs.getObject("order_line_id", UUID.class),
        rs.getLong("buyer_id"),
        rs.getLong("seller_id"),
        ReturnKind.valueOf(rs.getString("kind")),
        ReturnReason.valueOf(rs.getString("reason_code")),
        rs.getInt("qty"),
        rs.getObject("exchange_sku_id", Long.class),
        ReturnStatus.valueOf(rs.getString("status")),
        carrier == null ? null : CarrierCode.valueOf(carrier),
        rs.getString("pickup_tracking_no"),
        rs.getObject("refund_amount_krw", Long.class),
        rs.getObject("replacement_line_id", UUID.class),
        instant(rs, "requested_at"),
        rs.getBytes("refund_account_enc"),
        rs.getString("reject_reason"),
        instant(rs, "help_requested_at"),
        rs.getString("return_address"),
        rs.getObject("return_fee_krw", Long.class),
        rs.getString("reason_note"),
        instant(rs, "received_at"));
  }

  /** RECEIVED stamps the arrival time (BR-30 clock). Status guard: only from PICKUP_SCHEDULED. */
  void markReceived(UUID id, Instant at) {
    jdbc.sql(
            """
            UPDATE return_request SET status = 'RECEIVED', received_at = :at,
              updated_at = now(), version = version + 1
            WHERE id = :id AND status = 'PICKUP_SCHEDULED'
            """)
        .param("id", id)
        .param("at", Timestamp.from(at))
        .update();
  }

  /** Row lock by id for the scheduled auto refund, which acts for no seller. */
  Optional<ReturnRow> lockById(UUID id) {
    return jdbc.sql(
            "SELECT " + RETURN_COLUMNS + " FROM return_request r WHERE r.id = :id FOR UPDATE")
        .param("id", id)
        .query(ReturnRepository::map)
        .optional();
  }

  /** An undecided RETURN and when it arrived back at the seller. */
  record Arrival(UUID id, Instant receivedAt) {}

  /**
   * Undecided RETURN rows that arrived before the cutoff, oldest arrival first, keyset-paged after
   * {@code after} (null for the first page).
   */
  List<Arrival> receivedReturnsArrivedBefore(Instant cutoff, Arrival after, int limit) {
    return jdbc.sql(
            """
            SELECT id, received_at FROM return_request
            WHERE status = 'RECEIVED' AND kind = 'RETURN' AND received_at <= :cutoff
              AND (CAST(:afterAt AS TIMESTAMPTZ) IS NULL
                   OR (received_at, id) > (CAST(:afterAt AS TIMESTAMPTZ), CAST(:afterId AS UUID)))
            ORDER BY received_at, id
            LIMIT :limit
            """)
        .param("cutoff", Timestamp.from(cutoff))
        .param("afterAt", after == null ? null : Timestamp.from(after.receivedAt()))
        .param("afterId", after == null ? null : after.id())
        .param("limit", limit)
        .query((rs, n) -> new Arrival(rs.getObject("id", UUID.class), instant(rs, "received_at")))
        .list();
  }

  /** Buyer-facing order number for notifications. */
  Optional<String> orderNo(UUID orderId) {
    return jdbc.sql("SELECT order_no FROM orders WHERE id = :id")
        .param("id", orderId)
        .query(String.class)
        .optional();
  }

  /** Sets the help request once; a repeated request keeps the first timestamp. */
  void markHelpRequested(UUID id, Instant at) {
    jdbc.sql(
            """
            UPDATE return_request SET help_requested_at = :at, updated_at = now(), version = version + 1
            WHERE id = :id AND help_requested_at IS NULL
            """)
        .param("id", id)
        .param("at", Timestamp.from(at))
        .update();
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp ts = rs.getTimestamp(column);
    return ts == null ? null : ts.toInstant();
  }

  /** Variant id and its product, used to check that an exchange stays within the product. */
  record VariantRef(long id, long productId) {}
}
