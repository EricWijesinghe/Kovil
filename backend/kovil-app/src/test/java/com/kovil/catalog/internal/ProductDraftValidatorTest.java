package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.catalog.api.CatalogDtos.ProductDraft;
import com.kovil.catalog.api.CatalogDtos.ProductPatch;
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
  void modelInfoIsCappedAt500Chars() {
    assertThatCode(() -> ProductDraftValidator.validateDraft(draft("x".repeat(500))))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> ProductDraftValidator.validateDraft(draft("x".repeat(501))))
        .isInstanceOf(ApiException.class);
  }

  private static ProductDraft draft(String modelInfo) {
    return new ProductDraft(
        "Linen shirt",
        "",
        "Kovil",
        UUID.randomUUID(),
        39_000L,
        null,
        "regular",
        "KR",
        List.of(new VariantDraft("M", "black", 1)),
        List.of(),
        List.of("https://cdn.example.com/a.jpg"),
        modelInfo);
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
  void draftMayStartWithoutOptionsButListMustExist() {
    assertThatCode(() -> ProductDraftValidator.validateDraftVariants(List.of()))
        .doesNotThrowAnyException();
    assertThatThrownBy(() -> ProductDraftValidator.validateDraftVariants(null))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void patchStillRequiresOptionsWhenProvided() {
    assertThatThrownBy(() -> ProductDraftValidator.validateVariants(List.of()))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void patchRejectsInvalidImageUrlsAndSizeChart() {
    assertThatThrownBy(
            () ->
                ProductDraftValidator.validatePatch(
                    new ProductPatch(
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        List.of("ftp://x"),
                        null,
                        null,
                        null),
                    1_000L,
                    null))
        .isInstanceOf(ApiException.class);
    assertThatCode(
            () ->
                ProductDraftValidator.validatePatch(
                    new ProductPatch(
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        List.of("https://cdn.example.com/a.jpg"),
                        null,
                        null,
                        null),
                    1_000L,
                    null))
        .doesNotThrowAnyException();
  }

  @Test
  void validVariantsPass() {
    List<VariantDraft> ok =
        List.of(new VariantDraft("M", "black", 3), new VariantDraft("L", "black", 0));
    assertThatCode(() -> ProductDraftValidator.validateVariants(ok)).doesNotThrowAnyException();
  }

  @Test
  void measurementsNeedChestLengthShoulderAndSleeveOnEveryRow() {
    SizeRow full = new SizeRow("55", dec("56"), null, dec("58"), dec("48"), dec("57"));
    assertThatCode(() -> ProductDraftValidator.requireMeasurements(List.of(full)))
        .doesNotThrowAnyException();
    assertThatCode(() -> ProductDraftValidator.requireMeasurements(List.of()))
        .doesNotThrowAnyException();
    SizeRow noSleeve = new SizeRow("66", dec("58"), null, dec("60"), dec("48"), null);
    assertThatThrownBy(() -> ProductDraftValidator.requireMeasurements(List.of(full, noSleeve)))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void negativeShoulderOrSleeveIsRejectedInDraft() {
    SizeRow bad = new SizeRow("55", null, null, null, dec("-1"), null);
    assertThatThrownBy(
            () ->
                ProductDraftValidator.validatePatch(
                    new ProductPatch(
                        null, null, null, null, null, List.of(bad), null, null, null, null, null),
                    1_000L,
                    null))
        .isInstanceOf(ApiException.class);
  }

  private static BigDecimal dec(String v) {
    return new BigDecimal(v);
  }
}
