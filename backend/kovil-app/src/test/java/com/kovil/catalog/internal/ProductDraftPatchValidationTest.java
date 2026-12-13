package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.catalog.api.CatalogDtos.ColorChoice;
import com.kovil.catalog.api.CatalogDtos.ProductPatch;
import com.kovil.catalog.api.CatalogDtos.SizeRow;
import com.kovil.shared.web.ApiException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProductDraftPatchValidationTest {

  private static ProductPatch patch(List<SizeRow> chart, ColorChoice color) {
    return new ProductPatch(null, null, null, null, null, chart, color, null, null, null, null);
  }

  @Test
  void linkedStandardColourIsAccepted() {
    assertThatCode(
            () ->
                ProductDraftValidator.validatePatch(
                    patch(null, new ColorChoice("ivory", "크림")), 1000L, null))
        .doesNotThrowAnyException();
  }

  @Test
  void unlinkedFreeColourNameIsRejected() {
    assertThatThrownBy(
            () ->
                ProductDraftValidator.validatePatch(
                    patch(null, new ColorChoice(null, "먹색")), 1000L, null))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void unknownStandardCodeIsRejected() {
    assertThatThrownBy(
            () ->
                ProductDraftValidator.validatePatch(
                    patch(null, new ColorChoice("sunset", "sunset")), 1000L, null))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void clearedColourPasses() {
    assertThatCode(
            () ->
                ProductDraftValidator.validatePatch(
                    patch(null, new ColorChoice(null, null)), 1000L, null))
        .doesNotThrowAnyException();
  }

  @Test
  void negativeMeasurementInSizeChartIsRejected() {
    List<SizeRow> chart = List.of(new SizeRow("55", new BigDecimal("-1"), null, null, null, null));
    assertThatThrownBy(() -> ProductDraftValidator.validatePatch(patch(chart, null), 1000L, null))
        .isInstanceOf(ApiException.class);
  }
}
