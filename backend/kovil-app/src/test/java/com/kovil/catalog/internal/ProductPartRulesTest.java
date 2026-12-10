package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.CatalogDtos.Variant;
import com.kovil.catalog.api.ProductCheckInput;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductPartRulesTest {

  private static final ProductCheckInput INPUT = new ProductCheckInput("Tee", "", "Kovil", 7L, 0L);

  private final ProductRepository products = mock(ProductRepository.class);

  @Test
  void productWithoutOptionsIsRefused() {
    when(products.variants(anyLong())).thenReturn(List.of());

    assertThat(new VariantRequiredRule(products).violation(INPUT))
        .contains(VariantRequiredRule.CODE);
  }

  @Test
  void productWithOptionsPassesOptionRule() {
    when(products.variants(anyLong()))
        .thenReturn(List.of(new Variant(UUID.randomUUID(), "M", "black", null, 3)));

    assertThat(new VariantRequiredRule(products).violation(INPUT)).isEmpty();
  }

  @Test
  void productWithoutImageIsRefused() {
    when(products.images(anyLong())).thenReturn(List.of());

    assertThat(new ImageRequiredRule(products).violation(INPUT)).contains(ImageRequiredRule.CODE);
  }

  @Test
  void productWithImagePassesImageRule() {
    when(products.images(anyLong())).thenReturn(List.of("https://cdn.example.com/a.jpg"));

    assertThat(new ImageRequiredRule(products).violation(INPUT)).isEmpty();
  }
}
