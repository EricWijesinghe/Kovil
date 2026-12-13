package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Read-only SKU lookups for cart and checkout. Parameterized JdbcClient only. */
@Component
class CatalogSkuQuery implements CatalogSkuApi {

  private static final String SELECT =
      "SELECT v.id AS sku_id, v.public_id AS sku_public_id, p.public_id AS product_public_id,"
          + " p.seller_id, p.title, v.size, v.color, p.price_krw, p.status = 'LIVE' AS purchasable"
          + " FROM product_variant v JOIN products p ON p.id = v.product_id";

  private final JdbcClient jdbc;

  CatalogSkuQuery(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<SkuSnapshot> findByPublicId(UUID skuPublicId) {
    return jdbc.sql(SELECT + " WHERE v.public_id = :pid")
        .param("pid", skuPublicId)
        .query(CatalogSkuQuery::map)
        .optional();
  }

  @Override
  public List<SkuSnapshot> findByIds(Collection<Long> skuIds) {
    if (skuIds.isEmpty()) {
      return List.of();
    }
    return jdbc.sql(SELECT + " WHERE v.id IN (:ids)")
        .param("ids", skuIds)
        .query(CatalogSkuQuery::map)
        .list();
  }

  @Override
  public boolean anyCosmetics(Collection<Long> skuIds) {
    if (skuIds.isEmpty()) {
      return false;
    }
    return jdbc.sql(
            """
            SELECT EXISTS (
              WITH RECURSIVE anc AS (
                SELECT c.id, c.parent_id, c.slug FROM product_variant v
                  JOIN products p ON p.id = v.product_id
                  JOIN categories c ON c.id = p.category_id
                 WHERE v.id IN (:ids)
                UNION
                SELECT a.id, a.parent_id, a.slug FROM categories a JOIN anc ON a.id = anc.parent_id)
              SELECT 1 FROM anc WHERE slug = 'beauty')
            """)
        .param("ids", skuIds)
        .query(Boolean.class)
        .single();
  }

  private static SkuSnapshot map(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
    return new SkuSnapshot(
        rs.getLong("sku_id"),
        rs.getObject("sku_public_id", UUID.class),
        rs.getObject("product_public_id", UUID.class),
        rs.getLong("seller_id"),
        rs.getString("title"),
        rs.getString("size"),
        rs.getString("color"),
        rs.getLong("price_krw"),
        rs.getBoolean("purchasable"));
  }
}
