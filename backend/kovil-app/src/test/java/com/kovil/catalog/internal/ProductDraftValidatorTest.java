package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.catalog.api.CatalogDtos.VariantDraft;
import com.kovil.shared.web.ApiException;
import java.util.List;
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
}
