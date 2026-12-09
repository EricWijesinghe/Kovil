package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.catalog.api.CatalogDtos.StockPatch;
import com.kovil.catalog.api.CatalogDtos.VariantDraft;
import com.kovil.catalog.api.CatalogDtos.VariantStock;
import com.kovil.shared.web.ApiException;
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
        List.of(new VariantDraft("M", "black", null, 1), new VariantDraft("M", "black", null, 2));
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
    List<VariantDraft> neg = List.of(new VariantDraft("M", "black", null, -1));
    assertThatThrownBy(() -> ProductDraftValidator.validateVariants(neg))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void validVariantsPass() {
    List<VariantDraft> ok =
        List.of(new VariantDraft("M", "black", null, 3), new VariantDraft("L", "black", null, 0));
    assertThatCode(() -> ProductDraftValidator.validateVariants(ok)).doesNotThrowAnyException();
  }

  @Test
  void unlinkedFreeColourNameIsRejected() {
    List<VariantDraft> unlinked = List.of(new VariantDraft("M", "크림", null, 1));
    assertThatThrownBy(() -> ProductDraftValidator.validateVariants(unlinked))
        .isInstanceOf(ApiException.class);
    List<VariantDraft> linked = List.of(new VariantDraft("M", "크림", "ivory", 1));
    assertThatCode(() -> ProductDraftValidator.validateVariants(linked)).doesNotThrowAnyException();
  }
}
