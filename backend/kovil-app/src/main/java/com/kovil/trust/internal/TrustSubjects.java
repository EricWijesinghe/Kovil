package com.kovil.trust.internal;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Resolves API public ids to internal keys. Reads products and users; no cross-module calls. */
@Component
class TrustSubjects {

  record ProductRef(long id, long sellerId, UUID publicId) {}

  private final JdbcClient jdbc;

  TrustSubjects(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<ProductRef> product(UUID publicId) {
    return jdbc.sql("SELECT id, seller_id, public_id FROM products WHERE public_id = :p")
        .param("p", publicId)
        .query((rs, n) -> new ProductRef(rs.getLong("id"), rs.getLong("seller_id"), publicId))
        .optional();
  }

  Optional<Long> userId(UUID publicId) {
    return jdbc.sql("SELECT id FROM users WHERE public_id = :p")
        .param("p", publicId)
        .query(Long.class)
        .optional();
  }
}
