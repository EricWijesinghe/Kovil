package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.catalog.internal.NewcomerRepository.OwnedProduct;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class NewcomerAttributeServiceTest {

  private static final long SELLER = 7L;
  private static final long PRODUCT_ID = 42L;
  private static final long FOOD_CATEGORY = 3L;

  private final NewcomerRepository repo = mock(NewcomerRepository.class);
  private final NewcomerAttributeService service =
      new NewcomerAttributeService(repo, new ObjectMapper());

  @Test
  void schemaOfUnknownCategoryIsNotFound() {
    when(repo.categoryIdBySlug(anyString())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.schema("no-such")).isInstanceOf(ApiException.class);
  }

  @Test
  void schemaMapsSpecsWithBilingualLabels() {
    when(repo.categoryIdBySlug("food-pantry")).thenReturn(Optional.of(FOOD_CATEGORY));
    when(repo.schemaFor(FOOD_CATEGORY))
        .thenReturn(
            List.of(
                new AttributeSpec(
                    "storage", "ENUM", List.of("ambient"), true, "basis", "Storage", "보관")));

    var schema = service.schema("food-pantry");

    assertThat(schema.attributes())
        .singleElement()
        .satisfies(
            a -> {
              assertThat(a.key()).isEqualTo("storage");
              assertThat(a.label()).containsEntry("ko", "보관");
            });
  }

  @Test
  void saveOfUnownedProductIsNotFound() {
    UUID pid = UUID.randomUUID();
    when(repo.ownedProduct(pid, SELLER)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.save(SELLER, pid, Map.of())).isInstanceOf(ApiException.class);
    verify(repo, never()).saveAttributes(anyLong(), anyString());
  }

  @Test
  void validSaveWritesNormalisedJson() {
    UUID pid = UUID.randomUUID();
    when(repo.ownedProduct(pid, SELLER))
        .thenReturn(Optional.of(new OwnedProduct(PRODUCT_ID, FOOD_CATEGORY)));
    when(repo.schemaFor(FOOD_CATEGORY))
        .thenReturn(
            List.of(
                new AttributeSpec(
                    "storage", "ENUM", List.of("ambient", "frozen"), true, "b", "S", "보")));

    var saved = service.save(SELLER, pid, Map.of("storage", "ambient"));

    assertThat(saved.attributes()).containsEntry("storage", "ambient");
    verify(repo).saveAttributes(eq(PRODUCT_ID), eq("{\"storage\":\"ambient\"}"));
  }

  @Test
  void invalidSaveIsRejectedBeforeWrite() {
    UUID pid = UUID.randomUUID();
    when(repo.ownedProduct(pid, SELLER))
        .thenReturn(Optional.of(new OwnedProduct(PRODUCT_ID, FOOD_CATEGORY)));
    when(repo.schemaFor(FOOD_CATEGORY))
        .thenReturn(
            List.of(new AttributeSpec("storage", "ENUM", List.of("ambient"), true, "b", "S", "보")));

    assertThatThrownBy(() -> service.save(SELLER, pid, Map.of("storage", "chilled")))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).saveAttributes(anyLong(), anyString());
  }
}
