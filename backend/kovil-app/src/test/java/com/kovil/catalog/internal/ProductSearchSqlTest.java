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
        .containsEntry("freeShipMin", ProductQuery.DEFAULT_FREE_SHIP_MIN_KRW);
  }

  @Test
  void relevanceWithoutTextHasConstantSortValue() {
    ProductQuery q =
        new ProductQuery(null, null, null, null, null, null, ProductSort.RELEVANCE, "ko");

    assertThat(ProductSearchSql.sortValue(q)).isEqualTo("0");
  }

  @Test
  void popularSortUsesSalesCounterWhenEnabledAndLegacyCountOtherwise() {
    ProductQuery q =
        new ProductQuery(null, null, null, null, null, null, ProductSort.POPULAR, "ko");

    assertThat(ProductSearchSql.sortValue(q, null, true)).contains("product_sales_count");
    assertThat(ProductSearchSql.sortValue(q, null, true)).doesNotContain("order_lines");
    assertThat(ProductSearchSql.sortValue(q, null, false)).contains("order_lines");
    assertThat(ProductSearchSql.sortValue(q)).isEqualTo(ProductSearchSql.sortValue(q, null, false));
  }

  @Test
  void mostReviewsSortOrdersByReviewCountWithZeroFallback() {
    ProductQuery q =
        new ProductQuery(null, null, null, null, null, null, ProductSort.REVIEWS, "ko");

    assertThat(ProductSort.parse("REVIEWS")).isEqualTo(ProductSort.REVIEWS);
    assertThat(q.sort().direction()).isEqualTo("DESC");
    assertThat(ProductSearchSql.sortValue(q))
        .contains("product_review_stats")
        .contains("review_count")
        .contains("COALESCE");
  }

  @Test
  void facetViewOnlyForCategoryScopeWithoutTextOrAttributes() {
    ProductQuery plain =
        new ProductQuery(7L, null, null, null, null, null, ProductSort.NEWEST, "ko");
    ProductQuery withSize =
        new ProductQuery(7L, null, null, "M", null, null, ProductSort.NEWEST, "ko");
    ProductQuery withText =
        new ProductQuery(null, "hoodie", null, null, null, null, ProductSort.RELEVANCE, "ko");
    ProductQuery withPrice =
        new ProductQuery(null, null, null, null, 1000L, null, ProductSort.NEWEST, "ko");

    assertThat(ProductSearchSql.isCategoryScopeOnly(plain)).isTrue();
    assertThat(ProductSearchSql.isCategoryScopeOnly(withSize)).isFalse();
    assertThat(ProductSearchSql.isCategoryScopeOnly(withText)).isFalse();
    assertThat(ProductSearchSql.isCategoryScopeOnly(withPrice)).isFalse();
  }
}
