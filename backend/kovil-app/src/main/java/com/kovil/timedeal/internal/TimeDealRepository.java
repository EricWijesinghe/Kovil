package com.kovil.timedeal.internal;

import com.kovil.trust.api.ExposureBlock;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Deal, item and purchase SQL. Parameterized JdbcClient only; Instants bound as Timestamp. */
@Repository
class TimeDealRepository {

  private static final String LIVE =
      " d.status = 'SCHEDULED' AND d.starts_at <= :now AND d.ends_at > :now";

  private final JdbcClient jdbc;

  TimeDealRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Live items for the SKUs, minus items this buyer has used up or that are sold out. */
  List<ActiveItem> activeItems(long buyerId, Collection<Long> skuIds, Instant now) {
    return jdbc.sql(
            "SELECT i.id, i.sku_id, i.deal_price_krw, i.per_user_limit"
                + " FROM time_deal_item i JOIN time_deal d ON d.id = i.deal_id"
                + " WHERE i.sku_id IN (:skus) AND"
                + LIVE
                + " AND i.reserved_qty + i.sold_qty < i.stock_cap"
                + " AND COALESCE((SELECT SUM(p.qty) FROM time_deal_purchase p"
                + "   WHERE p.item_id = i.id AND p.buyer_id = :buyer AND p.status <> 'RELEASED'),"
                + "   0) < i.per_user_limit"
                + " ORDER BY i.id")
        .param("skus", skuIds)
        .param("buyer", buyerId)
        .param("now", Timestamp.from(now))
        .query((rs, n) -> new ActiveItem(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getInt(4)))
        .list();
  }

  /** Adds {@code qty} to the item's reserved count if the cap allows. Row-locks the item. */
  boolean reserveStock(long itemId, int qty, Instant now) {
    return jdbc.sql(
                "UPDATE time_deal_item i SET reserved_qty = i.reserved_qty + :qty"
                    + " FROM time_deal d"
                    + " WHERE i.id = :item AND d.id = i.deal_id AND"
                    + LIVE
                    + " AND i.reserved_qty + i.sold_qty + :qty <= i.stock_cap")
            .param("qty", qty)
            .param("item", itemId)
            .param("now", Timestamp.from(now))
            .update()
        == 1;
  }

  /** Units this buyer holds or has bought for the item, excluding released reservations. */
  int boughtQty(long itemId, long buyerId) {
    return jdbc.sql(
            "SELECT COALESCE(SUM(qty), 0) FROM time_deal_purchase"
                + " WHERE item_id = :item AND buyer_id = :buyer AND status <> 'RELEASED'")
        .param("item", itemId)
        .param("buyer", buyerId)
        .query(Integer.class)
        .single();
  }

  void insertPurchase(UUID orderId, long itemId, long buyerId, int qty) {
    jdbc.sql(
            "INSERT INTO time_deal_purchase (item_id, order_id, buyer_id, qty, status)"
                + " VALUES (:item, :order, :buyer, :qty, 'RESERVED')")
        .param("item", itemId)
        .param("order", orderId)
        .param("buyer", buyerId)
        .param("qty", qty)
        .update();
  }

  /** RESERVED to SOLD: reserved count drops, sold count rises. */
  void confirmPurchases(UUID orderId) {
    jdbc.sql(
            "WITH done AS (UPDATE time_deal_purchase SET status = 'SOLD'"
                + " WHERE order_id = :order AND status = 'RESERVED' RETURNING item_id, qty)"
                + " UPDATE time_deal_item i"
                + " SET reserved_qty = i.reserved_qty - r.qty, sold_qty = i.sold_qty + r.qty"
                + " FROM (SELECT item_id, SUM(qty) AS qty FROM done GROUP BY item_id) r"
                + " WHERE i.id = r.item_id")
        .param("order", orderId)
        .update();
  }

  /** RESERVED to RELEASED: the reserved count drops and the quota is returned. */
  void releasePurchases(UUID orderId) {
    jdbc.sql(
            "WITH done AS (UPDATE time_deal_purchase SET status = 'RELEASED'"
                + " WHERE order_id = :order AND status = 'RESERVED' RETURNING item_id, qty)"
                + " UPDATE time_deal_item i SET reserved_qty = i.reserved_qty - r.qty"
                + " FROM (SELECT item_id, SUM(qty) AS qty FROM done GROUP BY item_id) r"
                + " WHERE i.id = r.item_id")
        .param("order", orderId)
        .update();
  }

  /**
   * SOLD to RELEASED: the sold count drops, so stock and the buyer's per-user quota come back.
   * Limited to one SKU when skuId is set (a full return of that deal line); otherwise the whole
   * order.
   */
  /** Shrinks the SOLD purchase of one SKU by qty, only while it keeps at least one unit. */
  void reduceSoldQty(UUID orderId, long skuId, int qty) {
    jdbc.sql(
            "WITH done AS (UPDATE time_deal_purchase p SET qty = p.qty - :qty"
                + " FROM time_deal_item i"
                + " WHERE i.id = p.item_id AND p.order_id = :order AND p.status = 'SOLD'"
                + " AND i.sku_id = :sku AND p.qty > :qty"
                + " RETURNING p.item_id)"
                + " UPDATE time_deal_item i SET sold_qty = i.sold_qty - :qty"
                + " FROM done WHERE i.id = done.item_id")
        .param("order", orderId)
        .param("sku", skuId)
        .param("qty", qty)
        .update();
  }

  void releaseSoldPurchases(UUID orderId, Long skuId) {
    String skuFilter = skuId == null ? "" : " AND i.sku_id = :sku";
    var stmt =
        jdbc.sql(
                "WITH done AS (UPDATE time_deal_purchase p SET status = 'RELEASED'"
                    + " FROM time_deal_item i"
                    + " WHERE i.id = p.item_id AND p.order_id = :order AND p.status = 'SOLD'"
                    + skuFilter
                    + " RETURNING p.item_id, p.qty)"
                    + " UPDATE time_deal_item i SET sold_qty = i.sold_qty - r.qty"
                    + " FROM (SELECT item_id, SUM(qty) AS qty FROM done GROUP BY item_id) r"
                    + " WHERE i.id = r.item_id")
            .param("order", orderId);
    if (skuId != null) {
      stmt = stmt.param("sku", skuId);
    }
    stmt.update();
  }

  void insertDeal(UUID publicId, String title, Instant startsAt, Instant endsAt, long createdBy) {
    jdbc.sql(
            "INSERT INTO time_deal (public_id, title, starts_at, ends_at, created_by)"
                + " VALUES (:id, :title, :starts, :ends, :by)")
        .param("id", publicId)
        .param("title", title)
        .param("starts", Timestamp.from(startsAt))
        .param("ends", Timestamp.from(endsAt))
        .param("by", createdBy)
        .update();
  }

  /** Deal id, status and end by public id, for admin checks. */
  Optional<DealWindow> window(UUID publicId) {
    return jdbc.sql("SELECT id, status, ends_at FROM time_deal WHERE public_id = :id")
        .param("id", publicId)
        .query(
            (rs, n) ->
                new DealWindow(rs.getLong(1), rs.getString(2), rs.getTimestamp(3).toInstant()))
        .optional();
  }

  record DealWindow(long id, String status, Instant endsAt) {}

  /** Scheduled deals that have not ended yet, soonest first. */
  List<DealRow> upcoming(Instant now) {
    return jdbc.sql(
            "SELECT id, public_id, title, status, starts_at, ends_at FROM time_deal"
                + " WHERE status = 'SCHEDULED' AND ends_at > :now ORDER BY starts_at, id LIMIT 50")
        .param("now", Timestamp.from(now))
        .query(
            (rs, n) ->
                new DealRow(
                    rs.getLong(1),
                    rs.getObject(2, UUID.class),
                    rs.getString(3),
                    rs.getString(4),
                    rs.getTimestamp(5).toInstant(),
                    rs.getTimestamp(6).toInstant()))
        .list();
  }

  record DealRow(
      long id, UUID publicId, String title, String status, Instant startsAt, Instant endsAt) {}

  static String itemsSql() {
    return "SELECT i.deal_id, v.public_id, p.title, p.price_krw, i.deal_price_krw, i.stock_cap,"
        + " i.stock_cap - i.reserved_qty - i.sold_qty, i.per_user_limit"
        + " FROM time_deal_item i"
        + " JOIN product_variant v ON v.id = i.sku_id"
        + " JOIN products p ON p.id = v.product_id"
        + " WHERE i.deal_id IN (:deals) AND "
        + ExposureBlock.sellerNotBlocked("p")
        + " ORDER BY i.id";
  }

  List<ItemRow> itemsOf(Collection<Long> dealIds) {
    return jdbc.sql(itemsSql())
        .param("deals", dealIds)
        .query(
            (rs, n) ->
                new ItemRow(
                    rs.getLong(1),
                    rs.getObject(2, UUID.class),
                    rs.getString(3),
                    rs.getLong(4),
                    rs.getLong(5),
                    rs.getInt(6),
                    rs.getInt(7),
                    rs.getInt(8)))
        .list();
  }

  record ItemRow(
      long dealId,
      UUID skuPublicId,
      String productTitle,
      long regularPriceKrw,
      long dealPriceKrw,
      int stockCap,
      int remaining,
      int perUserLimit) {}

  void insertItem(long dealId, long skuId, long dealPriceKrw, int stockCap, int perUserLimit) {
    jdbc.sql(
            "INSERT INTO time_deal_item (deal_id, sku_id, deal_price_krw, stock_cap, per_user_limit)"
                + " VALUES (:deal, :sku, :price, :cap, :limit)")
        .param("deal", dealId)
        .param("sku", skuId)
        .param("price", dealPriceKrw)
        .param("cap", stockCap)
        .param("limit", perUserLimit)
        .update();
  }

  void cancel(UUID publicId) {
    jdbc.sql("UPDATE time_deal SET status = 'CANCELLED' WHERE public_id = :id")
        .param("id", publicId)
        .update();
  }
}
