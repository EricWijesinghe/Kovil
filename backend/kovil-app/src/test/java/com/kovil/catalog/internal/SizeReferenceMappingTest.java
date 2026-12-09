package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.CatalogDtos.SizeReference;
import com.kovil.catalog.api.CatalogDtos.SizeRow;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class SizeReferenceMappingTest {

  @Test
  void mapsKnownKoreanSizesToEveryReferenceSystemAndSkipsUnknownOnes() {
    var chart =
        List.of(
            new SizeRow("66", new BigDecimal("55"), null, new BigDecimal("70")),
            new SizeRow("XL", new BigDecimal("60"), null, null));

    assertThat(CatalogQueryService.sizeReference(chart))
        .containsExactly(new SizeReference("66", "8", "36", "10", "9"));
  }

  @Test
  void returnsEmptyWhenChartHasNoKnownSize() {
    assertThat(CatalogQueryService.sizeReference(List.of())).isEmpty();
  }
}
