package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.ProductCheckInput;
import java.util.List;
import org.junit.jupiter.api.Test;

class RequiredLabelRuleTest {

  private static final long CATEGORY = 7L;
  private static final long PRODUCT = 42L;

  private final NewcomerRepository repo = mock(NewcomerRepository.class);
  private final RequiredLabelRule rule = new RequiredLabelRule(repo);

  @Test
  void reportsFirstMissingRequiredLabel() {
    when(repo.schemaFor(CATEGORY))
        .thenReturn(List.of(spec("ingredients", true), spec("volume", true)));
    when(repo.hasAttribute(PRODUCT, "ingredients")).thenReturn(true);
    when(repo.hasAttribute(PRODUCT, "volume")).thenReturn(false);

    assertThat(rule.violation(input())).contains("LABEL_MISSING:volume");
  }

  @Test
  void passesWhenEveryRequiredLabelIsStored() {
    when(repo.schemaFor(anyLong()))
        .thenReturn(List.of(spec("ingredients", true), spec("skin_type", false)));
    when(repo.hasAttribute(eq(PRODUCT), eq("ingredients"))).thenReturn(true);

    assertThat(rule.violation(input())).isEmpty();
  }

  @Test
  void optionalLabelsNeverBlock() {
    when(repo.schemaFor(anyLong())).thenReturn(List.of(spec("skin_type", false)));

    assertThat(rule.violation(input())).isEmpty();
  }

  private static ProductCheckInput input() {
    return new ProductCheckInput("Serum", "", "Kovil", PRODUCT, CATEGORY);
  }

  private static AttributeSpec spec(String key, boolean required) {
    return new AttributeSpec(key, "TEXT", List.of(), required, null, key, key);
  }
}
