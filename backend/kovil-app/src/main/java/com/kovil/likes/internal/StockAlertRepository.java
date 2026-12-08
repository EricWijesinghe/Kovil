package com.kovil.likes.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Parameterized SQL only. Back-in-stock subscriptions and the stock check behind them. */
@Repository
class StockAlertRepository {

  private final JdbcClient jdbc;

  StockAlertRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** True when a new row was written. The primary key makes a repeat a no-op. */
  boolean insert(long userId, long productId) {
    return jdbc.sql(
                "INSERT INTO stock_alert (user_id, product_id) VALUES (:uid, :pid)"
                    + " ON CONFLICT (user_id, product_id) DO NOTHING")
            .param("uid", userId)
            .param("pid", productId)
            .update()
        == 1;
  }

  void delete(long userId, long productId) {
    jdbc.sql("DELETE FROM stock_alert WHERE user_id = :uid AND product_id = :pid")
        .param("uid", userId)
        .param("pid", productId)
        .update();
  }

  boolean exists(long userId, long productId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM stock_alert WHERE user_id = :uid AND product_id = :pid)")
        .param("uid", userId)
        .param("pid", productId)
        .query(Boolean.class)
        .single();
  }

  /** True when any variant of the product has sellable quantity (on hand minus held). */
  boolean hasSellable(UUID publicId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM product_variant v"
                + " JOIN products p ON p.id = v.product_id"
                + " JOIN inventory_level il ON il.sku_id = v.id"
                + " WHERE p.public_id = :pid AND il.on_hand - il.reserved > 0)")
        .param("pid", publicId)
        .query(Boolean.class)
        .single();
  }

  /** Removes and returns the subscribers of a product, so each alert goes out once. */
  List<Long> takeSubscribers(UUID publicId) {
    return jdbc.sql(
            "DELETE FROM stock_alert s USING products p"
                + " WHERE s.product_id = p.id AND p.public_id = :pid RETURNING s.user_id")
        .param("pid", publicId)
        .query(Long.class)
        .list();
  }

  Optional<String> title(UUID publicId) {
    return jdbc.sql("SELECT title FROM products WHERE public_id = :pid")
        .param("pid", publicId)
        .query(String.class)
        .optional();
  }
}
