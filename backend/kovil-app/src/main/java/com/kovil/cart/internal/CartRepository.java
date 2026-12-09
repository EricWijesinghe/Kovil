package com.kovil.cart.internal;

import com.kovil.cart.api.CartLine;
import com.kovil.shared.id.Ids;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Cart rows. Parameterized JdbcClient only. */
@Repository
class CartRepository {

  private final JdbcClient jdbc;

  CartRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<Long> findCartId(long userId) {
    return jdbc.sql("SELECT id FROM cart WHERE user_id = :uid")
        .param("uid", userId)
        .query(Long.class)
        .optional();
  }

  long ensureCart(long userId) {
    jdbc.sql(
            "INSERT INTO cart (public_id, user_id) VALUES (:pid, :uid) ON CONFLICT (user_id) DO NOTHING")
        .param("pid", Ids.newUuidV7())
        .param("uid", userId)
        .update();
    return findCartId(userId).orElseThrow();
  }

  void upsertItem(long cartId, long skuId, int qty) {
    jdbc.sql(
            "INSERT INTO cart_item (cart_id, sku_id, qty) VALUES (:cart, :sku, :qty)"
                + " ON CONFLICT (cart_id, sku_id) DO UPDATE SET qty = EXCLUDED.qty")
        .param("cart", cartId)
        .param("sku", skuId)
        .param("qty", qty)
        .update();
  }

  /** Keeps the larger of the stored and incoming qty so a replayed merge cannot double-count. */
  void mergeItem(long cartId, long skuId, int qty) {
    jdbc.sql(
            "INSERT INTO cart_item (cart_id, sku_id, qty) VALUES (:cart, :sku, :qty)"
                + " ON CONFLICT (cart_id, sku_id) DO UPDATE SET qty = GREATEST(cart_item.qty, EXCLUDED.qty)")
        .param("cart", cartId)
        .param("sku", skuId)
        .param("qty", qty)
        .update();
  }

  int deleteItem(long cartId, long skuId) {
    return jdbc.sql("DELETE FROM cart_item WHERE cart_id = :cart AND sku_id = :sku")
        .param("cart", cartId)
        .param("sku", skuId)
        .update();
  }

  List<CartLine> lines(long userId) {
    return jdbc.sql(
            "SELECT ci.sku_id, ci.qty FROM cart_item ci JOIN cart c ON c.id = ci.cart_id"
                + " WHERE c.user_id = :uid ORDER BY ci.added_at, ci.sku_id")
        .param("uid", userId)
        .query((rs, n) -> new CartLine(rs.getLong("sku_id"), rs.getInt("qty")))
        .list();
  }

  void deleteAll(long userId) {
    jdbc.sql("DELETE FROM cart_item WHERE cart_id = (SELECT id FROM cart WHERE user_id = :uid)")
        .param("uid", userId)
        .update();
  }
}
