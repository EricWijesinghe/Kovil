package com.kovil.bundle.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.bundle.api.BundleDtos.BundleDraft;
import com.kovil.bundle.api.BundleDtos.ComponentDraft;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BundleServiceValidationTest {

  private static final UUID SKU = UUID.randomUUID();

  @Test
  void acceptsAWellFormedDraft() {
    var draft =
        new BundleDraft("Kitchen kit", 9_000L, "kitchen", List.of(new ComponentDraft(SKU, 2)));

    assertThatCode(() -> BundleService.validateDraft(draft)).doesNotThrowAnyException();
  }

  @Test
  void rejectsDuplicateComponentsAndBadQuantities() {
    var dup =
        new BundleDraft(
            "Kit", 1_000L, null, List.of(new ComponentDraft(SKU, 1), new ComponentDraft(SKU, 1)));
    var zeroQty = new BundleDraft("Kit", 1_000L, null, List.of(new ComponentDraft(SKU, 0)));

    assertThatThrownBy(() -> BundleService.validateDraft(dup)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> BundleService.validateDraft(zeroQty)).isInstanceOf(ApiException.class);
  }

  @Test
  void rejectsNonPositivePriceAndEmptyKit() {
    var free = new BundleDraft("Kit", 0L, null, List.of(new ComponentDraft(SKU, 1)));
    var empty = new BundleDraft("Kit", 1_000L, null, List.of());

    assertThatThrownBy(() -> BundleService.validateDraft(free)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> BundleService.validateDraft(empty)).isInstanceOf(ApiException.class);
  }
}
