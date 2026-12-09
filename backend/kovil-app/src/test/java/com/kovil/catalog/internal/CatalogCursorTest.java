package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorCodec;
import org.junit.jupiter.api.Test;

class CatalogCursorTest {

  @Test
  void roundTripsTimestampKeysWithColons() {
    CatalogCursor in = new CatalogCursor("2026-12-07T01:02:03.123456Z", 99L);
    CatalogCursor out = CatalogCursor.decode(CursorCodec.encode(in.position()));
    assertThat(out).isEqualTo(in);
  }

  @Test
  void blankCursorMeansFirstPage() {
    assertThat(CatalogCursor.decode(null)).isNull();
    assertThat(CatalogCursor.decode(" ")).isNull();
  }

  @Test
  void malformedCursorIsRejected() {
    assertThatThrownBy(() -> CatalogCursor.decode("%%%")).isInstanceOf(ApiException.class);
  }

  @Test
  void sortParsingFallsBackToNewest() {
    assertThat(ProductSort.parse(null)).isEqualTo(ProductSort.NEWEST);
    assertThat(ProductSort.parse("PRICE_ASC")).isEqualTo(ProductSort.PRICE_ASC);
    assertThatThrownBy(() -> ProductSort.parse("RANDOM")).isInstanceOf(ApiException.class);
  }

  @Test
  void reviewsSortParsesAndRanksByReviewCount() {
    assertThat(ProductSort.parse("REVIEWS")).isEqualTo(ProductSort.REVIEWS);
    ProductQuery q =
        new ProductQuery(null, null, null, null, null, null, ProductSort.REVIEWS, "en");
    assertThat(ProductSearchSql.sortValue(q))
        .contains("product_review_stats")
        .contains("review_count");
  }
}
