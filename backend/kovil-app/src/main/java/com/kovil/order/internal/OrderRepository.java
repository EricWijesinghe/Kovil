package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.AdminOrderItem;
import com.kovil.order.internal.OrderRows.HistoryRow;
import com.kovil.order.internal.OrderRows.LabelRow;
import com.kovil.order.internal.OrderRows.LineRow;
import com.kovil.order.internal.OrderRows.LineStatus;
import com.kovil.order.internal.OrderRows.NewLine;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.PackingKey;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Order, seller group and line rows. Parameterized JdbcClient only. */
@Repository
class OrderRepository {

  private static final String ORDER_COLUMNS =
      "o.id, o.order_no, o.buyer_id, o.status, o.items_krw, o.discount_krw, o.shipping_krw,"
          + " o.total_krw, o.reservation_expires_at, o.created_at, o.paid_at";

  /** A line's own status once shipped alone; a delivered or confirmed group carries its lines. */
  private static final String ITEM_STATUS =
      "CASE WHEN so.status IN ('DELIVERED','PURCHASE_CONFIRMED','REFUNDED') OR ol.status IS NULL"
          + " THEN so.status ELSE ol.status END";

  /** Qty of line {@code ol} refunded through completed RETURN requests (returns module rows). */
  private static final String RETURNED_QTY =
      "COALESCE((SELECT SUM(r.qty) FROM return_request r WHERE r.order_id = ol.order_id"
          + " AND r.order_line_id = ol.id"
          + " AND r.kind = 'RETURN' AND r.status = 'COMPLETED'), 0)";

  private static final String SELLER_COLUMNS =
      "so.id, so.order_id, so.seller_id, so.status, so.subtotal_krw, so.carrier_code,"
          + " so.tracking_no, so.shipped_at,"
          + " (SELECT max(sh.delivered_at) FROM shipment sh WHERE sh.seller_order_id = so.id)"
          + " AS delivered_at,"
          + " (SELECT o.paid_at FROM orders o WHERE o.id = so.order_id) AS paid_at";

  private final JdbcClient jdbc;

  OrderRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  String nextOrderNo() {
    return jdbc.sql(
            "SELECT 'KV-' || to_char(now() AT TIME ZONE 'Asia/Seoul', 'YYYYMMDD') || '-'"
                + " || lpad(nextval('order_no_seq')::text, 6, '0')")
        .query(String.class)
        .single();
  }

  void insertOrder(
      UUID id,
      String orderNo,
      long buyerId,
      UUID addressId,
      long items,
      long discount,
      long shipping,
      long points,
      long total,
      Instant expires,
      String deliveryMessageKo) {
    jdbc.sql(
            "INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, discount_krw,"
                + " shipping_krw, points_krw, total_krw, reservation_expires_at, delivery_message_ko)"
                + " VALUES (:id, :no, :buyer, :addr, 'PENDING_PAYMENT', :items, :discount, :shipping,"
                + " :points, :total, :exp, :msg)")
        .param("id", id)
        .param("no", orderNo)
        .param("buyer", buyerId)
        .param("addr", addressId)
        .param("items", items)
        .param("discount", discount)
        .param("shipping", shipping)
        .param("points", points)
        .param("total", total)
        .param("exp", Timestamp.from(expires))
        .param("msg", deliveryMessageKo)
        .update();
  }

  void insertSellerOrder(UUID id, UUID orderId, long sellerId, long subtotal) {
    jdbc.sql(
            "INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, payable_krw)"
                + " VALUES (:id, :oid, :seller, 'PENDING_PAYMENT', :sub, :sub)")
        .param("id", id)
        .param("oid", orderId)
        .param("seller", sellerId)
        .param("sub", subtotal)
        .update();
  }

  void insertLine(NewLine l) {
    jdbc.sql(
            "INSERT INTO order_lines (id, order_id, seller_order_id, sku_id, sku_public_id,"
                + " product_title, size, color, qty, unit_price_krw, line_total_krw)"
                + " VALUES (:id, :oid, :soid, :sku, :skuPid, :title, :size, :color, :qty, :unit,"
                + " :line)")
        .param("id", l.id())
        .param("oid", l.orderId())
        .param("soid", l.sellerOrderId())
        .param("sku", l.skuId())
        .param("skuPid", l.skuPublicId())
        .param("title", l.title())
        .param("size", l.size())
        .param("color", l.color())
        .param("qty", l.qty())
        .param("unit", l.unitPriceKrw())
        .param("line", l.lineTotalKrw())
        .update();
  }

  /** First line, its thumbnail and line count per order, for the buyer order list. */
  record ListPreview(
      UUID orderId, String firstItemTitle, String thumbnailUrl, int itemCount, boolean preparing) {}

  Map<UUID, ListPreview> listPreviews(List<UUID> orderIds) {
    if (orderIds.isEmpty()) {
      return Map.of();
    }
    return jdbc
        .sql(
            """
            SELECT DISTINCT ON (l.order_id) l.order_id, l.product_title,
              (SELECT i.url FROM product_variant v JOIN product_images i ON i.product_id = v.product_id
                WHERE v.id = l.sku_id ORDER BY i.sort, i.id LIMIT 1) AS thumb,
              count(*) OVER (PARTITION BY l.order_id) AS line_count,
              EXISTS (SELECT 1 FROM seller_orders s
                       WHERE s.order_id = l.order_id AND s.status = 'PREPARING') AS preparing
            FROM order_lines l
            WHERE l.order_id IN (:ids)
            ORDER BY l.order_id, l.id
            """)
        .param("ids", orderIds)
        .query(
            (rs, n) ->
                new ListPreview(
                    rs.getObject("order_id", UUID.class),
                    rs.getString("product_title"),
                    rs.getString("thumb"),
                    rs.getInt("line_count"),
                    rs.getBoolean("preparing")))
        .list()
        .stream()
        .collect(java.util.stream.Collectors.toMap(ListPreview::orderId, p -> p));
  }

  long pointsKrw(UUID id) {
    return jdbc.sql("SELECT points_krw FROM orders WHERE id = :id")
        .param("id", id)
        .query(Long.class)
        .single();
  }

  Optional<Instant> cancelledAt(UUID id) {
    return jdbc.sql("SELECT o.cancelled_at FROM orders o WHERE o.id = :id")
        .param("id", id)
        .query((rs, n) -> instant(rs, "cancelled_at"))
        .optional()
        .flatMap(Optional::ofNullable);
  }

  Optional<String> cancelReason(UUID id) {
    return jdbc.sql("SELECT o.cancel_reason FROM orders o WHERE o.id = :id")
        .param("id", id)
        .query(String.class)
        .optional();
  }

  Optional<OrderRow> findOrder(UUID id) {
    return jdbc.sql("SELECT " + ORDER_COLUMNS + " FROM orders o WHERE o.id = :id")
        .param("id", id)
        .query(OrderRepository::orderRow)
        .optional();
  }

  /** Row lock for every state change: serializes payment, expiry, cancel and seller updates. */
  Optional<OrderRow> lockOrder(UUID id) {
    return jdbc.sql("SELECT " + ORDER_COLUMNS + " FROM orders o WHERE o.id = :id FOR UPDATE")
        .param("id", id)
        .query(OrderRepository::orderRow)
        .optional();
  }

  void extendReservation(UUID id, Instant until) {
    jdbc.sql(
            "UPDATE orders SET reservation_expires_at = :until, updated_at = now()"
                + " WHERE id = :id AND status = 'PENDING_PAYMENT'"
                + " AND reservation_expires_at < :until")
        .param("until", Timestamp.from(until))
        .param("id", id)
        .update();
  }

  /** Buyer cancel request awaiting the seller's decision. */
  /** shipped: the seller's group (or any of its lines) already carries a tracking number. */
  record CancelRequestRow(
      UUID id, UUID orderId, String reasonCode, Instant requestedAt, boolean shipped) {}

  private static final String CANCEL_REQUEST_COLUMNS =
      "r.id, r.order_id, r.reason_code, r.requested_at,"
          + " (so.tracking_no IS NOT NULL OR EXISTS (SELECT 1 FROM order_lines ol"
          + "   WHERE ol.seller_order_id = so.id AND ol.tracking_no IS NOT NULL)) AS shipped";

  /** The requesting seller's group on the request's order. */
  private static final String CANCEL_REQUEST_FROM =
      " FROM order_cancel_request r JOIN seller_orders so"
          + " ON so.order_id = r.order_id AND so.seller_id = :seller";

  private static CancelRequestRow cancelRequestRow(ResultSet rs, int n) throws SQLException {
    return new CancelRequestRow(
        rs.getObject("id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getString("reason_code"),
        rs.getTimestamp("requested_at").toInstant(),
        rs.getBoolean("shipped"));
  }

  boolean hasPendingCancelRequest(UUID orderId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM order_cancel_request"
                + " WHERE order_id = :o AND status = 'PENDING')")
        .param("o", orderId)
        .query(Boolean.class)
        .single();
  }

  void insertCancelRequest(UUID id, UUID orderId, long buyerId, String reasonCode) {
    jdbc.sql(
            "INSERT INTO order_cancel_request (id, order_id, buyer_id, reason_code, status)"
                + " VALUES (:id, :o, :b, :r, 'PENDING')")
        .param("id", id)
        .param("o", orderId)
        .param("b", buyerId)
        .param("r", reasonCode)
        .update();
  }

  /** Pending request on an order the seller has a group in; locked for the decision. */
  Optional<CancelRequestRow> lockPendingCancelRequest(UUID id, long sellerId) {
    return jdbc.sql(
            "SELECT "
                + CANCEL_REQUEST_COLUMNS
                + CANCEL_REQUEST_FROM
                + " WHERE r.id = :id AND r.status = 'PENDING'"
                + " FOR UPDATE OF r")
        .param("id", id)
        .param("seller", sellerId)
        .query(OrderRepository::cancelRequestRow)
        .optional();
  }

  // shortcut: first 100 pending requests, no cursor paging, upgrade when a seller queues more
  List<CancelRequestRow> pendingCancelRequests(long sellerId) {
    return jdbc.sql(
            "SELECT "
                + CANCEL_REQUEST_COLUMNS
                + CANCEL_REQUEST_FROM
                + " WHERE r.status = 'PENDING'"
                + " ORDER BY r.requested_at, r.id LIMIT 100")
        .param("seller", sellerId)
        .query(OrderRepository::cancelRequestRow)
        .list();
  }

  /** Every tracking number the seller's group on this order shipped under (group or per line). */
  List<String> sellerTrackingNos(UUID orderId, long sellerId) {
    return jdbc.sql(
            "SELECT so.tracking_no FROM seller_orders so"
                + " WHERE so.order_id = :o AND so.seller_id = :seller AND so.tracking_no IS NOT NULL"
                + " UNION SELECT ol.tracking_no FROM order_lines ol"
                + " JOIN seller_orders so ON so.id = ol.seller_order_id"
                + " WHERE so.order_id = :o AND so.seller_id = :seller AND ol.tracking_no IS NOT NULL")
        .param("o", orderId)
        .param("seller", sellerId)
        .query(String.class)
        .list();
  }

  void decideCancelRequest(UUID id, String status) {
    jdbc.sql("UPDATE order_cancel_request SET status = :s, decided_at = now() WHERE id = :id")
        .param("s", status)
        .param("id", id)
        .update();
  }

  /**
   * Order aggregate = earliest state among its seller groups (see {@link OrderState#aggregate}).
   */
  void syncAggregate(UUID orderId) {
    List<OrderState> states = sellerOrders(orderId).stream().map(SellerOrderRow::status).toList();
    updateOrderStatus(orderId, OrderState.aggregate(states), null);
  }

  void updateOrderStatus(UUID id, OrderState status, String reason) {
    jdbc.sql(
            "UPDATE orders SET status = :st, version = version + 1, updated_at = now(),"
                + " cancel_reason = COALESCE(CAST(:reason AS TEXT), cancel_reason),"
                + " paid_at = CASE WHEN :st = 'PAID' THEN now() ELSE paid_at END,"
                + " cancelled_at = CASE WHEN :st = 'CANCELLED' THEN now() ELSE cancelled_at END"
                + " WHERE id = :id")
        .param("st", status.name())
        .param("reason", reason)
        .param("id", id)
        .update();
  }

  List<SellerOrderRow> sellerOrders(UUID orderId) {
    return jdbc.sql(
            "SELECT "
                + SELLER_COLUMNS
                + " FROM seller_orders so WHERE so.order_id = :oid"
                + " ORDER BY so.created_at, so.id")
        .param("oid", orderId)
        .query(OrderRepository::sellerRow)
        .list();
  }

  /**
   * Take rates snapshotted on each seller settlement line of the order, keyed by seller order id.
   */
  Map<UUID, FeeRates> settlementRates(UUID orderId) {
    return jdbc
        .sql(
            "SELECT seller_order_id, commission_rate_bp, pg_fee_rate_bp FROM seller_settlement"
                + " WHERE order_id = :oid AND commission_rate_bp IS NOT NULL")
        .param("oid", orderId)
        .query(
            (rs, n) ->
                Map.entry(
                    rs.getObject("seller_order_id", UUID.class),
                    new FeeRates(rs.getInt("commission_rate_bp"), rs.getInt("pg_fee_rate_bp"))))
        .list()
        .stream()
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
  }

  /** Basis-point take rates of one seller settlement line. */
  record FeeRates(int commissionRateBp, int pgFeeRateBp) {}

  Optional<SellerOrderRow> lockSellerOrder(UUID id, long sellerId) {
    return jdbc.sql(
            "SELECT "
                + SELLER_COLUMNS
                + " FROM seller_orders so"
                + " WHERE so.id = :id AND so.seller_id = :seller FOR UPDATE")
        .param("id", id)
        .param("seller", sellerId)
        .query(OrderRepository::sellerRow)
        .optional();
  }

  /** Row lock on a seller group by id alone, for the post-return rollup (no seller scope). */
  Optional<SellerOrderRow> lockSellerOrderById(UUID id) {
    return jdbc.sql(
            "SELECT " + SELLER_COLUMNS + " FROM seller_orders so WHERE so.id = :id FOR UPDATE")
        .param("id", id)
        .query(OrderRepository::sellerRow)
        .optional();
  }

  /** True when completed RETURN requests cover the full quantity of every line in the group. */
  boolean sellerOrderFullyReturned(UUID sellerOrderId) {
    return Boolean.TRUE.equals(
        jdbc.sql(
                "SELECT NOT EXISTS (SELECT 1 FROM order_lines ol"
                    + " WHERE ol.seller_order_id = :id AND ol.qty > "
                    + RETURNED_QTY
                    + ")")
            .param("id", sellerOrderId)
            .query(Boolean.class)
            .single());
  }

  Optional<PackingKey> packingKey(UUID sellerOrderId) {
    return jdbc.sql(
            "SELECT o.buyer_id, o.address_id FROM seller_orders so JOIN orders o ON o.id = so.order_id"
                + " WHERE so.id = :id")
        .param("id", sellerOrderId)
        .query(OrderRepository::packingKeyRow)
        .optional();
  }

  /** Recipients of the other seller groups already carrying this waybill. */
  List<PackingKey> trackingOwners(String carrierCode, String trackingNo, UUID exceptId) {
    return jdbc.sql(
            "SELECT o.buyer_id, o.address_id FROM order_lines ol JOIN orders o ON o.id = ol.order_id"
                + " WHERE ol.carrier_code = :carrier AND ol.tracking_no = :tracking"
                + " AND ol.seller_order_id <> :id")
        .param("carrier", carrierCode)
        .param("tracking", trackingNo)
        .param("id", exceptId)
        .query(OrderRepository::packingKeyRow)
        .list();
  }

  /** Seller groups still to ship, oldest first. Only the fields a courier label needs. */
  List<LabelRow> labelRows(long sellerId, int limit) {
    return jdbc.sql(
            "SELECT so.id, o.buyer_id, o.address_id, o.delivery_message_ko FROM seller_orders so"
                + " JOIN orders o ON o.id = so.order_id"
                + " WHERE so.seller_id = :seller AND so.status IN ('PAID', 'PREPARING')"
                + " ORDER BY so.created_at LIMIT :limit")
        .param("seller", sellerId)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new LabelRow(
                    rs.getObject("id", UUID.class),
                    rs.getLong("buyer_id"),
                    rs.getObject("address_id", UUID.class),
                    rs.getString("delivery_message_ko")))
        .list();
  }

  private static PackingKey packingKeyRow(ResultSet rs, int n) throws SQLException {
    return new PackingKey(rs.getLong("buyer_id"), rs.getObject("address_id", UUID.class));
  }

  /** Lines on the group waybill go back to following the group; per-item waybills stay. */
  void clearShipment(UUID id) {
    jdbc.sql(
            "UPDATE order_lines SET status = NULL, carrier_code = NULL, tracking_no = NULL, shipped_at = NULL"
                + " WHERE seller_order_id = :id AND status = 'SHIPPED'"
                + " AND tracking_no = (SELECT tracking_no FROM seller_orders WHERE id = :id)")
        .param("id", id)
        .update();
    jdbc.sql(
            "UPDATE seller_orders SET status = 'PREPARING', carrier_code = NULL, tracking_no = NULL,"
                + " shipped_at = NULL, version = version + 1, updated_at = now() WHERE id = :id")
        .param("id", id)
        .update();
  }

  /** Effective status of every line in a seller group, for the item-to-group rollup. */
  List<LineStatus> groupLineStatuses(UUID sellerOrderId) {
    return jdbc.sql(
            "SELECT ol.id, "
                + ITEM_STATUS
                + " AS item_status FROM order_lines ol JOIN seller_orders so ON so.id = ol.seller_order_id"
                + " WHERE ol.seller_order_id = :gid ORDER BY ol.id")
        .param("gid", sellerOrderId)
        .query(
            (rs, n) ->
                new LineStatus(
                    rs.getObject("id", UUID.class),
                    OrderState.valueOf(rs.getString("item_status"))))
        .list();
  }

  void updateSellerOrderStatus(UUID id, OrderState status) {
    jdbc.sql(
            "UPDATE seller_orders SET status = :st, version = version + 1, updated_at = now()"
                + " WHERE id = :id")
        .param("st", status.name())
        .param("id", id)
        .update();
  }

  /** Whole-group ship: lines not already shipped alone take the group waybill. */
  void setShipment(UUID id, String carrierCode, String trackingNo) {
    jdbc.sql(
            "UPDATE order_lines SET status = 'SHIPPED', carrier_code = :carrier, tracking_no = :tracking,"
                + " shipped_at = now() WHERE seller_order_id = :id AND status IS NULL")
        .param("carrier", carrierCode)
        .param("tracking", trackingNo)
        .param("id", id)
        .update();
    jdbc.sql(
            "UPDATE seller_orders SET status = 'SHIPPED', carrier_code = :carrier,"
                + " tracking_no = :tracking, shipped_at = now(), version = version + 1, updated_at = now()"
                + " WHERE id = :id")
        .param("carrier", carrierCode)
        .param("tracking", trackingNo)
        .param("id", id)
        .update();
  }

  /** One line ships on its own waybill. The caller has checked the line is still open. */
  void setItemShipment(UUID lineId, String carrierCode, String trackingNo) {
    jdbc.sql(
            "UPDATE order_lines SET status = 'SHIPPED', carrier_code = :carrier, tracking_no = :tracking,"
                + " shipped_at = now() WHERE id = :id AND status IS NULL")
        .param("carrier", carrierCode)
        .param("tracking", trackingNo)
        .param("id", lineId)
        .update();
  }

  List<LineRow> lines(UUID orderId) {
    return jdbc.sql(
            "SELECT ol.id, ol.seller_order_id, ol.sku_public_id, p.public_id AS product_public_id,"
                + " ol.product_title, ol.size, ol.color, ol.qty, ol.unit_price_krw, ol.line_total_krw,"
                + " "
                + ITEM_STATUS
                + " AS item_status, ol.carrier_code, ol.tracking_no, ol.shipped_at, "
                + RETURNED_QTY
                + " AS returned_qty"
                + " FROM order_lines ol JOIN seller_orders so ON so.id = ol.seller_order_id"
                + " JOIN product_variant v ON v.id = ol.sku_id"
                + " JOIN products p ON p.id = v.product_id"
                + " WHERE ol.order_id = :oid ORDER BY ol.id")
        .param("oid", orderId)
        .query(
            (rs, n) ->
                new LineRow(
                    rs.getObject("id", UUID.class),
                    rs.getObject("seller_order_id", UUID.class),
                    rs.getObject("sku_public_id", UUID.class),
                    rs.getObject("product_public_id", UUID.class),
                    rs.getString("product_title"),
                    rs.getString("size"),
                    rs.getString("color"),
                    rs.getInt("qty"),
                    rs.getLong("unit_price_krw"),
                    rs.getLong("line_total_krw"),
                    OrderState.valueOf(rs.getString("item_status")),
                    rs.getString("carrier_code"),
                    rs.getString("tracking_no"),
                    instant(rs, "shipped_at"),
                    rs.getInt("returned_qty")))
        .list();
  }

  /** Unpaid orders whose reservation is still live: candidates for resuming payment. */
  /**
   * Serialises checkouts per buyer for the rest of the transaction, so the open-order count below
   * cannot be raced past its limit by two concurrent requests.
   */
  void lockBuyerCheckout(long buyerId) {
    jdbc.sql("SELECT 1 FROM (SELECT pg_advisory_xact_lock(:b)) AS l")
        .param("b", buyerId)
        .query(Integer.class)
        .single();
  }

  /** Unpaid orders whose hold has not lapsed yet: the ones that still block stock. */
  long countOpenPending(long buyerId, Instant now) {
    return jdbc.sql(
            "SELECT count(*) FROM orders WHERE buyer_id = :buyer AND status = 'PENDING_PAYMENT'"
                + " AND reservation_expires_at > :now")
        .param("buyer", buyerId)
        .param("now", Timestamp.from(now))
        .query(Long.class)
        .single();
  }

  List<OrderRow> pendingForBuyer(long buyerId, Instant now, int limit) {
    return jdbc.sql(
            "SELECT "
                + ORDER_COLUMNS
                + " FROM orders o WHERE o.buyer_id = :buyer AND o.status = 'PENDING_PAYMENT'"
                + " AND o.reservation_expires_at > :now ORDER BY o.created_at DESC, o.id DESC LIMIT :limit")
        .param("buyer", buyerId)
        .param("now", Timestamp.from(now))
        .param("limit", limit)
        .query(OrderRepository::orderRow)
        .list();
  }

  List<OrderRow> buyerOrders(long buyerId, UUID after, int limit, OrderListFilter filter) {
    return jdbc.sql(
            "SELECT "
                + ORDER_COLUMNS
                + " FROM orders o WHERE o.buyer_id = :buyer"
                + filter.predicate()
                + " AND (CAST(:after AS UUID) IS NULL OR (o.created_at, o.id) < (SELECT created_at, id"
                + " FROM orders WHERE id = :after)) ORDER BY o.created_at DESC, o.id DESC LIMIT :limit")
        .param("buyer", buyerId)
        .param("after", after)
        .param("limit", limit)
        .query(OrderRepository::orderRow)
        .list();
  }

  List<SellerOrderRow> sellerOrderPage(long sellerId, UUID after, int limit) {
    return jdbc.sql(
            "SELECT "
                + SELLER_COLUMNS
                + " FROM seller_orders so"
                + " WHERE so.seller_id = :seller AND (CAST(:after AS UUID) IS NULL"
                + " OR (so.created_at, so.id) < (SELECT created_at, id FROM seller_orders WHERE id = :after))"
                + " ORDER BY so.created_at DESC, so.id DESC LIMIT :limit")
        .param("seller", sellerId)
        .param("after", after)
        .param("limit", limit)
        .query(OrderRepository::sellerRow)
        .list();
  }

  /**
   * Status moments of one order, oldest first, read from the timestamps the order and its seller
   * orders already keep. shortcut: no history table, so a status set twice shows its last time
   * only.
   */
  List<HistoryRow> historyRows(UUID orderId) {
    return jdbc.sql(
            """
            SELECT 'PAID' AS status, o.paid_at AS at FROM orders o WHERE o.id = :id AND o.paid_at IS NOT NULL
            UNION ALL SELECT 'CANCELLED', o.cancelled_at FROM orders o WHERE o.id = :id AND o.cancelled_at IS NOT NULL
            UNION ALL SELECT 'SHIPPED', so.shipped_at FROM seller_orders so WHERE so.order_id = :id AND so.shipped_at IS NOT NULL
            UNION ALL SELECT 'DELIVERED', so.delivered_at FROM seller_orders so WHERE so.order_id = :id AND so.delivered_at IS NOT NULL
            UNION ALL SELECT 'PURCHASE_CONFIRMED', so.confirmed_at FROM seller_orders so WHERE so.order_id = :id AND so.confirmed_at IS NOT NULL
            ORDER BY at
            """)
        .param("id", orderId)
        .query((rs, n) -> new HistoryRow(rs.getString("status"), instant(rs, "at")))
        .list();
  }

  /** Public id of the buyer on an order, or null when the order does not exist. */
  UUID buyerPublicId(UUID orderId) {
    return jdbc.sql(
            "SELECT u.public_id FROM orders o JOIN users u ON u.id = o.buyer_id WHERE o.id = :id")
        .param("id", orderId)
        .query(UUID.class)
        .optional()
        .orElse(null);
  }

  List<AdminOrderItem> adminPage(
      String status,
      String orderNo,
      String trackingNo,
      Long sellerId,
      UUID buyerPublicId,
      UUID after,
      int limit) {
    return jdbc.sql(
            "SELECT o.id, o.order_no, o.status, o.total_krw, o.created_at, u.public_id AS"
                + " buyer_public_id, (SELECT count(*) FROM seller_orders s WHERE s.order_id = o.id)"
                + " AS sellers FROM orders o JOIN users u ON u.id = o.buyer_id"
                + " WHERE (CAST(:st AS TEXT) IS NULL OR o.status = :st)"
                + " AND (CAST(:no AS TEXT) IS NULL OR o.order_no = :no)"
                + " AND (CAST(:tn AS TEXT) IS NULL OR EXISTS (SELECT 1 FROM seller_orders s"
                + " LEFT JOIN shipment sh ON sh.seller_order_id = s.id WHERE s.order_id = o.id"
                + " AND (s.tracking_no = :tn OR sh.tracking_no = :tn)))"
                + " AND (CAST(:seller AS BIGINT) IS NULL OR EXISTS (SELECT 1 FROM seller_orders s"
                + " WHERE s.order_id = o.id AND s.seller_id = :seller))"
                + " AND (CAST(:buyer AS UUID) IS NULL OR u.public_id = :buyer)"
                + " AND (CAST(:after AS UUID) IS NULL OR (o.created_at, o.id) < (SELECT created_at, id"
                + " FROM orders WHERE id = :after)) ORDER BY o.created_at DESC, o.id DESC LIMIT :limit")
        .param("st", status)
        .param("no", orderNo)
        .param("tn", trackingNo)
        .param("seller", sellerId)
        .param("buyer", buyerPublicId)
        .param("after", after)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new AdminOrderItem(
                    rs.getObject("id", UUID.class),
                    rs.getString("order_no"),
                    rs.getString("status"),
                    rs.getLong("total_krw"),
                    rs.getObject("buyer_public_id", UUID.class),
                    rs.getInt("sellers"),
                    instant(rs, "created_at")))
        .list();
  }

  /** Pending orders whose 15-minute hold has run out. Locks are taken per order by the caller. */
  List<UUID> expiredPending(int limit) {
    return jdbc.sql(
            "SELECT id FROM orders WHERE status = 'PENDING_PAYMENT'"
                + " AND reservation_expires_at < now() ORDER BY reservation_expires_at LIMIT :limit")
        .param("limit", limit)
        .query(UUID.class)
        .list();
  }

  private static OrderRow orderRow(ResultSet rs, int n) throws SQLException {
    return new OrderRow(
        rs.getObject("id", UUID.class),
        rs.getString("order_no"),
        rs.getLong("buyer_id"),
        OrderState.valueOf(rs.getString("status")),
        rs.getLong("items_krw"),
        rs.getLong("discount_krw"),
        rs.getLong("shipping_krw"),
        rs.getLong("total_krw"),
        instant(rs, "reservation_expires_at"),
        instant(rs, "created_at"),
        instant(rs, "paid_at"));
  }

  private static SellerOrderRow sellerRow(ResultSet rs, int n) throws SQLException {
    return new SellerOrderRow(
        rs.getObject("id", UUID.class),
        rs.getObject("order_id", UUID.class),
        rs.getLong("seller_id"),
        OrderState.valueOf(rs.getString("status")),
        rs.getLong("subtotal_krw"),
        rs.getString("carrier_code"),
        rs.getString("tracking_no"),
        instant(rs, "shipped_at"),
        instant(rs, "delivered_at"),
        instant(rs, "paid_at"));
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp ts = rs.getTimestamp(column);
    return ts == null ? null : ts.toInstant();
  }
}
