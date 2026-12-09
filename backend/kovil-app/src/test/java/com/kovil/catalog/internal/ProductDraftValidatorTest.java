package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.catalog.api.CatalogDtos.SizeRow;
import com.kovil.catalog.api.CatalogDtos.StockPatch;
import com.kovil.catalog.api.CatalogDtos.TranslationPreviewDraft;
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
  void submitNeedsActualChestAndLengthForEverySize() {
    assertThatThrownBy(() -> ProductDraftValidator.validateMeasured(List.of()))
        .isInstanceOf(ApiException.class);
    SizeRow missingChest = new SizeRow("55", null, null, BigDecimal.valueOf(58));
    assertThatThrownBy(() -> ProductDraftValidator.validateMeasured(List.of(missingChest)))
        .isInstanceOf(ApiException.class);
    SizeRow ok = new SizeRow("55", BigDecimal.valueOf(56), null, BigDecimal.valueOf(58));
    assertThatCode(() -> ProductDraftValidator.validateMeasured(List.of(ok)))
        .doesNotThrowAnyException();
  }

  @Test
  void translationPreviewNeedsKoreanTitle() {
    assertThatThrownBy(
            () -> ProductDraftValidator.validatePreview(new TranslationPreviewDraft(" ", "")))
        .isInstanceOf(ApiException.class);
    assertThatCode(
            () -> ProductDraftValidator.validatePreview(new TranslationPreviewDraft("자켓", null)))
        .doesNotThrowAnyException();
  }

  @Test
  void validVariantsPass() {
    List<VariantDraft> ok =
        List.of(new VariantDraft("M", "black", 3), new VariantDraft("L", "black", 0));
    assertThatCode(() -> ProductDraftValidator.validateVariants(ok)).doesNotThrowAnyException();
  }
}
