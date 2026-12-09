package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.CatalogDtos.ListRequest;
import com.kovil.catalog.api.CatalogDtos.ProductListPage;
import com.kovil.seller.api.SellerApi;
import com.kovil.system.SettingsService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CatalogQueryServiceSearchTest {

  private static final CatalogQueryRepository.SummaryRow POPULAR_ROW =
      new CatalogQueryRepository.SummaryRow(
          1L,
          UUID.randomUUID(),
          "Popular coat",
          "brand",
          39_000L,
          null,
          "",
          Instant.now(),
          true,
          "1");
  private static final CatalogQueryRepository.SummaryRow CARDIGAN_ROW =
      new CatalogQueryRepository.SummaryRow(
          2L,
          UUID.randomUUID(),
          "Wool cardigan",
          "brand",
          42_000L,
          null,
          "",
          Instant.now(),
          false,
          "2");

  private CatalogQueryRepository queries;
  private CatalogQueryService service;

  @BeforeEach
  void setUp() {
    queries = mock(CatalogQueryRepository.class);
    SemanticRerank semantic = mock(SemanticRerank.class);
    ProductFacets facets = mock(ProductFacets.class);
    service =
        new CatalogQueryService(
            queries,
            mock(ProductRepository.class),
            facets,
            mock(SellerApi.class),
            semantic,
            mock(SettingsService.class),
            mock(CatalogCache.class));
  }

  @Test
  void typoRetryReturnsCorrectedResultsWhenOriginalMisses() {
    whenTextIs("cardigen", List.of());
    whenTextIs("cardigan", List.of(CARDIGAN_ROW));

    ProductListPage page = service.list(search("cardigen", false));

    assertThat(page.didYouMean()).isEqualTo("cardigan");
    assertThat(page.items()).hasSize(1);
    assertThat(page.similar()).isEmpty();
  }

  @Test
  void noResultFallbackShowsPopularItemsAsSimilar() {
    whenTextIs("hanbok jacket wool", List.of());
    when(queries.listLive(any(), any(), anyInt(), any()))
        .thenAnswer(
            inv -> {
              ProductQuery q = inv.getArgument(0);
              return q.sort() == ProductSort.POPULAR ? List.of(POPULAR_ROW) : List.of();
            });

    ProductListPage page = service.list(search("hanbok jacket wool", false));

    assertThat(page.items()).isEmpty();
    assertThat(page.didYouMean()).isNull();
    assertThat(page.similar()).hasSize(1);
    assertThat(page.similar().get(0).title()).isEqualTo("Popular coat");
  }

  @Test
  void exactSearchSkipsCorrectionAndFallback() {
    whenTextIs("cardigen", List.of());

    ProductListPage page = service.list(search("cardigen", true));

    assertThat(page.didYouMean()).isNull();
    assertThat(page.similar()).isEmpty();
  }

  @Test
  void firstPageWithFacetsReportsFullMatchCount() {
    whenTextIs("cardigan", List.of(CARDIGAN_ROW));
    when(queries.countLive(argText("cardigan"), any())).thenReturn(37L);
    ListRequest req =
        new ListRequest(
            null,
            "cardigan",
            null,
            null,
            null,
            null,
            null,
            null,
            40,
            "ko",
            null,
            false,
            true,
            false);

    assertThat(service.list(req).total()).isEqualTo(37L);
  }

  @Test
  void totalIsNullWithoutFacets() {
    whenTextIs("cardigan", List.of(CARDIGAN_ROW));

    assertThat(service.list(search("cardigan", false)).total()).isNull();
  }

  private void whenTextIs(String text, List<CatalogQueryRepository.SummaryRow> rows) {
    when(queries.listLive(argText(text), any(), anyInt(), any())).thenReturn(rows);
  }

  private static ProductQuery argText(String text) {
    return org.mockito.ArgumentMatchers.argThat(q -> q != null && text.equals(q.text()));
  }

  private static ListRequest search(String q, boolean exact) {
    return new ListRequest(
        null, q, null, null, null, null, null, null, 40, "ko", null, false, false, exact);
  }
}
