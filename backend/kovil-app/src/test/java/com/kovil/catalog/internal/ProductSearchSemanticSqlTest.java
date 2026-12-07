package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProductSearchSemanticSqlTest {

  private static final ProductQuery Q =
      new ProductQuery(null, "후드티", null, null, null, null, ProductSort.RELEVANCE, "ko");

  @Test
  void vectorAddsSemanticMatchAndHybridRelevance() {
    ProductSearchSql.Filter f = ProductSearchSql.filter(Q, "[0.1]");

    assertThat(f.where()).contains("1 - (p.embedding <=> CAST(:qvec AS vector)) >= :minSim");
    assertThat(f.params())
        .containsEntry("qvec", "[0.1]")
        .containsEntry("minSim", ProductSearchSql.SEMANTIC_MIN_SIM)
        .containsEntry("vecWeight", ProductSearchSql.SEMANTIC_WEIGHT);
    assertThat(ProductSearchSql.sortValue(Q, "[0.1]")).contains(":vecWeight").contains("ts_rank");
  }

  @Test
  void noVectorKeepsPureFtsSql() {
    ProductSearchSql.Filter f = ProductSearchSql.filter(Q, null);

    assertThat(f.where()).doesNotContain("embedding").doesNotContain("qvec");
    assertThat(f.params()).doesNotContainKey("qvec");
    assertThat(ProductSearchSql.sortValue(Q, null)).doesNotContain("embedding");
  }
}
