package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.catalog.api.CatalogDtos.SizeRow;
import com.kovil.catalog.api.CatalogDtos.StockPatch;
import com.kovil.catalog.api.CatalogDtos.VariantDraft;
import com.kovil.catalog.api.CatalogDtos.VariantStock;
import com.kovil.shared.web.ApiException;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductDraftValidatorTest {

  @Test
  void compareAtMustNotBeBelowPrice() {
    assertThatThrownBy(() -> ProductDraftValidator.validatePrice(1_000L, 900L))
        .isInstanceOf(ApiException.class);
    assertThatCode(() -> ProductDraftValidator.validatePrice(1_000L, 1_000L))
        .doesNotThrowAnyException();
  }

  @Test
  void priceMustBePositive() {
    assertThatThrownBy(() -> ProductDraftValidator.validatePrice(0L, null))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void duplicateSizeColorPairIsRejected() {
    List<VariantDraft> dup =
        List.of(new VariantDraft("M", "black", 1), new VariantDraft("M", "black", 2));
    assertThatThrownBy(() -> ProductDraftValidator.validateVariants(dup))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void stockPatchRejectsNegativeAndDuplicateOptionIds() {
    UUID id = UUID.randomUUID();
    StockPatch negative = new StockPatch(List.of(new VariantStock(id, -1)));
    StockPatch duplicate =
        new StockPatch(List.of(new VariantStock(id, 1), new VariantStock(id, 2)));
    assertThatThrownBy(() -> ProductDraftValidator.validateStockPatch(negative))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> ProductDraftValidator.validateStockPatch(duplicate))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void stockOutOfRangeIsRejected() {
    List<VariantDraft> neg = List.of(new VariantDraft("M", "black", -1));
    assertThatThrownBy(() -> ProductDraftValidator.validateVariants(neg))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void validVariantsPass() {
    List<VariantDraft> ok =
        List.of(new VariantDraft("M", "black", 3), new VariantDraft("L", "black", 0));
    assertThatCode(() -> ProductDraftValidator.validateVariants(ok)).doesNotThrowAnyException();
  }

  @Test
  void measurementsRequireEverySizeRowToHaveChestAndLength() {
    List<SizeRow> complete =
        List.of(new SizeRow("55", new BigDecimal("56"), null, new BigDecimal("58")));
    List<SizeRow> gap = List.of(new SizeRow("66", new BigDecimal("58"), null, null));

    assertThatCode(() -> ProductDraftValidator.requireMeasurements(complete))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> ProductDraftValidator.requireMeasurements(gap))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> ProductDraftValidator.requireMeasurements(List.of()))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void englishTitleMustBeNonBlankAndWithinLimit() {
    assertThatCode(() -> ProductDraftValidator.validateEnglishTitle("Wool Coat"))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> ProductDraftValidator.validateEnglishTitle("  "))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> ProductDraftValidator.validateEnglishTitle("x".repeat(201)))
        .isInstanceOf(ApiException.class);
  }
}
