package com.kovil.catalog.internal;

import com.kovil.catalog.api.ProductPhotoApi;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Reads the first product photo by public id. Read-only; no caching needed for inbox pages. */
@Component
class ProductPhotos implements ProductPhotoApi {

  private final JdbcClient jdbc;

  ProductPhotos(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<String> firstPhoto(UUID productPublicId) {
    return jdbc.sql(
            """
            SELECT i.url FROM product_images i
              JOIN products p ON p.id = i.product_id
             WHERE p.public_id = :pid
             ORDER BY i.sort, i.id
             LIMIT 1
            """)
        .param("pid", productPublicId)
        .query(String.class)
        .optional();
  }
}
