package com.kovil.review.internal;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only product lookup for review ownership and visibility checks (catalog-owned table). */
@Repository
class ReviewProductRepository {

  record ProductRef(long id, UUID publicId, long sellerId) {}

  private static final String SELECT = "SELECT id, public_id, seller_id FROM products WHERE ";

  private final JdbcClient jdbc;

  ReviewProductRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<ProductRef> findByPublicId(UUID publicId) {
    return jdbc.sql(SELECT + "public_id = :key")
        .param("key", publicId)
        .query(ReviewProductRepository::map)
        .optional();
  }

  Optional<ProductRef> findById(long id) {
    return jdbc.sql(SELECT + "id = :key")
        .param("key", id)
        .query(ReviewProductRepository::map)
        .optional();
  }

  private static ProductRef map(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
    return new ProductRef(
        rs.getLong("id"), rs.getObject("public_id", UUID.class), rs.getLong("seller_id"));
  }
}
