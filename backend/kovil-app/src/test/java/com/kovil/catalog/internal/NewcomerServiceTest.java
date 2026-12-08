package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.bundle.api.BundleApi;
import com.kovil.catalog.api.NewcomerDtos.NeedDetail;
import com.kovil.catalog.api.NewcomerDtos.NeedList;
import com.kovil.catalog.internal.NewcomerRepository.CategoryRow;
import com.kovil.catalog.internal.NewcomerRepository.NeedRow;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NewcomerServiceTest {

  private final NewcomerRepository repo = mock(NewcomerRepository.class);
  private final BundleApi bundles = mock(BundleApi.class);
  private final NewcomerService service = new NewcomerService(repo, bundles);

  @Test
  void needsUseKoreanNamesForKoLocale() {
    when(repo.needs()).thenReturn(List.of(new NeedRow("kitchen", "Kitchen", "주방")));

    NeedList list = service.needs("ko");

    assertThat(list.items()).singleElement().satisfies(n -> assertThat(n.name()).isEqualTo("주방"));
  }

  @Test
  void needsFallBackToEnglishForOtherLocales() {
    when(repo.needs()).thenReturn(List.of(new NeedRow("kitchen", "Kitchen", "주방")));

    assertThat(service.needs("vi").items())
        .singleElement()
        .satisfies(n -> assertThat(n.name()).isEqualTo("Kitchen"));
  }

  @Test
  void needDetailCarriesLocalisedCategoriesAndLiveBundles() {
    UUID id = UUID.randomUUID();
    when(repo.need("kitchen")).thenReturn(Optional.of(new NeedRow("kitchen", "Kitchen", "주방")));
    when(repo.categoriesFor("kitchen"))
        .thenReturn(List.of(new CategoryRow(id, "food-pantry", "Pantry", "식료품", "basket")));
    when(bundles.liveByNeed("kitchen")).thenReturn(List.of());

    NeedDetail detail = service.need("kitchen", "ko");

    assertThat(detail.name()).isEqualTo("주방");
    assertThat(detail.categories())
        .singleElement()
        .satisfies(
            c -> {
              assertThat(c.name()).isEqualTo("식료품");
              assertThat(c.id()).isEqualTo(id);
            });
    assertThat(detail.bundles()).isEmpty();
  }

  @Test
  void unknownNeedIsNotFound() {
    when(repo.need(anyString())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.need("nope", "en")).isInstanceOf(ApiException.class);
  }
}
