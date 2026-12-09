package com.kovil.catalog.internal;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL for needs, need-to-category links, attribute schemas and seller product attributes. */
@Repository
class NewcomerRepository {

  record NeedRow(String slug, String nameEn, String nameKo) {}

  record CategoryRow(UUID id, String slug, String nameEn, String nameKo, String icon) {}

  record OwnedProduct(long id, long categoryId) {}

  private final JdbcClient jdbc;

  NewcomerRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<NeedRow> needs() {
    return jdbc.sql(
            "SELECT slug, names->>'en', names->>'ko' FROM newcomer_need ORDER BY sort, slug")
        .query((rs, n) -> new NeedRow(rs.getString(1), rs.getString(2), rs.getString(3)))
        .list();
  }

  Optional<NeedRow> need(String slug) {
    return jdbc.sql("SELECT slug, names->>'en', names->>'ko' FROM newcomer_need WHERE slug = :slug")
        .param("slug", slug)
        .query((rs, n) -> new NeedRow(rs.getString(1), rs.getString(2), rs.getString(3)))
        .optional();
  }

  List<CategoryRow> categoriesFor(String needSlug) {
    return jdbc.sql(
            """
            SELECT c.public_id, c.slug, c.names->>'en', c.names->>'ko', c.icon
            FROM newcomer_need_category nc JOIN categories c ON c.id = nc.category_id
            WHERE nc.need_slug = :need
            ORDER BY c.sort, c.id
            """)
        .param("need", needSlug)
        .query(
            (rs, n) ->
                new CategoryRow(
                    rs.getObject(1, UUID.class),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getString(4),
                    rs.getString(5)))
        .list();
  }

  Optional<Long> categoryIdBySlug(String slug) {
    return jdbc.sql("SELECT id FROM categories WHERE slug = :slug")
        .param("slug", slug)
        .query(Long.class)
        .optional();
  }

  /** Schema rows of the category and its ancestors (children inherit their parent's fields). */
  List<AttributeSpec> schemaFor(long categoryId) {
    return jdbc.sql(
            """
            WITH RECURSIVE anc AS (
                SELECT id, parent_id FROM categories WHERE id = :cid
                UNION ALL
                SELECT c.id, c.parent_id FROM categories c JOIN anc ON c.id = anc.parent_id
            )
            SELECT s.attr_key, s.value_type, s.enum_values, s.required, s.legal_basis,
                   s.label->>'en', s.label->>'ko'
            FROM product_attr_schema s JOIN anc ON anc.id = s.category_id
            ORDER BY s.attr_key
            """)
        .param("cid", categoryId)
        .query((rs, n) -> mapSpec(rs))
        .list();
  }

  Optional<OwnedProduct> ownedProduct(UUID publicId, long sellerId) {
    return jdbc.sql(
            "SELECT id, category_id FROM products WHERE public_id = :pid AND seller_id = :seller")
        .param("pid", publicId)
        .param("seller", sellerId)
        .query((rs, n) -> new OwnedProduct(rs.getLong(1), rs.getLong(2)))
        .optional();
  }

  /** True when the product already stores a value for the attribute key. */
  boolean hasAttribute(long productId, String attrKey) {
    return jdbc.sql("SELECT jsonb_exists(attrs, :key) FROM products WHERE id = :id")
        .param("key", attrKey)
        .param("id", productId)
        .query(Boolean.class)
        .optional()
        .orElse(false);
  }

  void saveAttributes(long productId, String json) {
    jdbc.sql(
            """
            UPDATE products SET attrs = CAST(:attrs AS jsonb), version = version + 1,
                                updated_at = now()
            WHERE id = :id
            """)
        .param("attrs", json)
        .param("id", productId)
        .update();
  }

  private static AttributeSpec mapSpec(ResultSet rs) throws SQLException {
    Array enums = rs.getArray(3);
    List<String> values = List.of((String[]) enums.getArray());
    return new AttributeSpec(
        rs.getString(1),
        rs.getString(2),
        values,
        rs.getBoolean(4),
        rs.getString(5),
        rs.getString(6),
        rs.getString(7));
  }
}
