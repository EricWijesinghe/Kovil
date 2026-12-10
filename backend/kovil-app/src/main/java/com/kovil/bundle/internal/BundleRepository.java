package com.kovil.bundle.internal;

import com.kovil.bundle.api.BundleDtos.ComponentLine;
import com.kovil.trust.api.ExposureBlock;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL for bundles and their component SKUs. Stock is read from inventory_level, never stored. */
@Repository
class BundleRepository {

  private static final String BUNDLE_COLUMNS =
      "id, public_id, seller_id, need_slug, title, price_krw, status";

  record BundleRow(
      long id,
      UUID publicId,
      long sellerId,
      String needSlug,
      String title,
      long priceKrw,
      String status) {}

  record SkuRow(long id, long sellerId, String productStatus, long priceKrw) {}

  record ComponentRef(long skuId, int qty) {}

  private final JdbcClient jdbc;

  BundleRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<BundleRow> findByPublicId(UUID publicId) {
    return jdbc.sql("SELECT " + BUNDLE_COLUMNS + " FROM bundle WHERE public_id = :pid")
        .param("pid", publicId)
        .query((rs, n) -> mapBundle(rs))
        .optional();
  }

  /** LIVE bundles for one need. Oldest first so the hub order is stable. */
  static String liveByNeedSql() {
    return "SELECT "
        + BUNDLE_COLUMNS
        + " FROM bundle WHERE need_slug = :need AND status = 'LIVE'"
        // A bundle is hidden when any component product belongs to a blocked seller.
        + " AND NOT EXISTS (SELECT 1 FROM bundle_component bc"
        + " JOIN product_variant v ON v.id = bc.sku_id JOIN products p ON p.id = v.product_id"
        + " WHERE bc.bundle_id = bundle.id AND NOT ("
        + ExposureBlock.sellerNotBlocked("p")
        + "))"
        + " ORDER BY id";
  }

  List<BundleRow> liveByNeed(String needSlug) {
    return jdbc.sql(liveByNeedSql()).param("need", needSlug).query((rs, n) -> mapBundle(rs)).list();
  }

  Optional<SkuRow> sku(UUID skuPublicId) {
    return jdbc.sql(
            """
            SELECT v.id, p.seller_id, p.status, p.price_krw
            FROM product_variant v JOIN products p ON p.id = v.product_id
            WHERE v.public_id = :pid
            """)
        .param("pid", skuPublicId)
        .query((rs, n) -> new SkuRow(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getLong(4)))
        .optional();
  }

  boolean needExists(String slug) {
    return jdbc.sql("SELECT count(*) FROM newcomer_need WHERE slug = :slug")
            .param("slug", slug)
            .query(Long.class)
            .single()
        > 0;
  }

  long insertBundle(UUID publicId, long sellerId, String needSlug, String title, long priceKrw) {
    return jdbc.sql(
            """
            INSERT INTO bundle (public_id, seller_id, need_slug, title, price_krw)
            VALUES (:pid, :seller, :need, :title, :price) RETURNING id
            """)
        .param("pid", publicId)
        .param("seller", sellerId)
        .param("need", needSlug)
        .param("title", title)
        .param("price", priceKrw)
        .query(Long.class)
        .single();
  }

  void insertComponent(long bundleId, long skuId, int qty) {
    jdbc.sql("INSERT INTO bundle_component (bundle_id, sku_id, qty) VALUES (:b, :sku, :qty)")
        .param("b", bundleId)
        .param("sku", skuId)
        .param("qty", qty)
        .update();
  }

  void setStatus(long bundleId, String status) {
    jdbc.sql("UPDATE bundle SET status = :status, updated_at = now() WHERE id = :id")
        .param("status", status)
        .param("id", bundleId)
        .update();
  }

  List<ComponentRef> componentRefs(long bundleId) {
    return jdbc.sql(
            "SELECT sku_id, qty FROM bundle_component WHERE bundle_id = :id ORDER BY sku_id")
        .param("id", bundleId)
        .query((rs, n) -> new ComponentRef(rs.getLong(1), rs.getInt(2)))
        .list();
  }

  List<ComponentLine> lines(long bundleId) {
    return jdbc.sql(
            """
            SELECT v.public_id, p.title, v.size, v.color, bc.qty
            FROM bundle_component bc
            JOIN product_variant v ON v.id = bc.sku_id
            JOIN products p ON p.id = v.product_id
            WHERE bc.bundle_id = :id
            ORDER BY bc.sku_id
            """)
        .param("id", bundleId)
        .query(
            (rs, n) ->
                new ComponentLine(
                    rs.getObject(1, UUID.class),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getString(4),
                    rs.getInt(5)))
        .list();
  }

  List<BundleStock.Component> stockRows(long bundleId) {
    return jdbc.sql(
            """
            SELECT bc.qty, COALESCE(il.on_hand - il.reserved, 0), (p.status = 'LIVE')
            FROM bundle_component bc
            JOIN product_variant v ON v.id = bc.sku_id
            JOIN products p ON p.id = v.product_id
            LEFT JOIN inventory_level il ON il.sku_id = bc.sku_id
            WHERE bc.bundle_id = :id
            """)
        .param("id", bundleId)
        .query((rs, n) -> new BundleStock.Component(rs.getInt(1), rs.getInt(2), rs.getBoolean(3)))
        .list();
  }

  private static BundleRow mapBundle(ResultSet rs) throws SQLException {
    return new BundleRow(
        rs.getLong("id"),
        rs.getObject("public_id", UUID.class),
        rs.getLong("seller_id"),
        rs.getString("need_slug"),
        rs.getString("title"),
        rs.getLong("price_krw"),
        rs.getString("status"));
  }
}
