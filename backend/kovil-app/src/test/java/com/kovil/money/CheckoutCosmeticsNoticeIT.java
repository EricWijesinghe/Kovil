package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.internal.CheckoutService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Checkout preview flags cosmetics so the no-return notice shows before payment (IR 고-15). */
class CheckoutCosmeticsNoticeIT extends MoneyFlowSupport {

  @Autowired private CheckoutService checkout;

  @Test
  void previewFlagsAnItemUnderTheBeautyTree() {
    long buyer = newUser();
    Sku sku = liveSku(newUser(), 20_000, 5);
    long beauty =
        jdbc.sql(
                "INSERT INTO categories (slug, names) VALUES ('beauty', '{}'::jsonb)"
                    + " ON CONFLICT (slug) DO UPDATE SET slug = EXCLUDED.slug RETURNING id")
            .query(Long.class)
            .single();
    jdbc.sql(
            "UPDATE categories SET parent_id = :b WHERE id = (SELECT p.category_id FROM products p"
                + " JOIN product_variant v ON v.product_id = p.id WHERE v.id = :s)")
        .param("b", beauty)
        .param("s", sku.skuId())
        .update();
    setCart(buyer, sku, 1);

    assertThat(checkout.preview(buyer, List.of(), 0).hasCosmetics()).isTrue();
  }

  @Test
  void previewIsNotFlaggedForOtherCategories() {
    long buyer = newUser();
    setCart(buyer, liveSku(newUser(), 20_000, 5), 1);

    assertThat(checkout.preview(buyer, List.of(), 0).hasCosmetics()).isFalse();
  }
}
