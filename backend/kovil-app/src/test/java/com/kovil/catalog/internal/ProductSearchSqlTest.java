package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProductSearchSqlTest {

  @Test
  void plainListingHasOnlyLiveFilter() {
    ProductSearchSql.Filter f =
        ProductSearchSql.filter(
            new ProductQuery(null, null, null, null, null, null, ProductSort.NEWEST, "ko"));

    assertThat(f.where()).isEqualTo(" WHERE p.status = 'LIVE'");
    assertThat(f.params()).isEmpty();
  }

  @Test
  void textAddsBoundLikePatternAndRelevance() {
    ProductQuery q =
        new ProductQuery(null, "50%", null, null, null, null, ProductSort.RELEVANCE, "ko");

    ProductSearchSql.Filter f = ProductSearchSql.filter(q);

    assertThat(f.where()).contains(":q").contains("ILIKE :like");
    assertThat(f.params()).containsEntry("q", "50%").containsEntry("like", "%50\\%%");
    assertThat(ProductSearchSql.sortValue(q)).contains("ts_rank");
  }

  @Test
  void colorAndFreeShippingAreBoundFilters() {
    ProductQuery q =
        new ProductQuery(
            null, null, null, null, "navy", null, null, true, ProductSort.POPULAR, "ko");

    ProductSearchSql.Filter f = ProductSearchSql.filter(q);

    assertThat(f.where()).contains("v.color = :color").contains("p.price_krw >= :freeShipMin");
    assertThat(f.params())
        .containsEntry("color", "navy")
        .containsEntry("freeShipMin", ProductSearchSql.FREE_SHIPPING_MIN_KRW);
  }

  @Test
  void relevanceWithoutTextHasConstantSortValue() {
    ProductQuery q =
        new ProductQuery(null, null, null, null, null, null, ProductSort.RELEVANCE, "ko");

    assertThat(ProductSearchSql.sortValue(q)).isEqualTo("0");
  }
}
