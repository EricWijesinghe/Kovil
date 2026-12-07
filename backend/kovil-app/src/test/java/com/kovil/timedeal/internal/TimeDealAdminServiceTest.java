package com.kovil.timedeal.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.CatalogSkuApi;
import com.kovil.catalog.api.SkuSnapshot;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.timedeal.api.TimeDealDtos.AddItemRequest;
import com.kovil.timedeal.api.TimeDealDtos.CreateDealRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TimeDealAdminServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");
  private static final Actor STAFF = new Actor(1L, Set.of());

  private final TimeDealRepository repo = mock(TimeDealRepository.class);
  private final CatalogSkuApi catalog = mock(CatalogSkuApi.class);
  private final TimeDealAdminService admin =
      new TimeDealAdminService(repo, catalog, Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void rejectsWindowThatDoesNotEndAfterItStarts() {
    CreateDealRequest bad = new CreateDealRequest("Flash", NOW, NOW);

    assertThatThrownBy(() -> admin.createDeal(STAFF, bad)).isInstanceOf(ApiException.class);
    verify(repo, never()).insertDeal(any(), any(), any(), any(), anyLong());
  }

  @Test
  void acceptsValidWindow() {
    CreateDealRequest ok =
        new CreateDealRequest(" Flash ", NOW.plusSeconds(60), NOW.plusSeconds(600));

    assertThat(admin.createDeal(STAFF, ok)).isNotNull();
  }

  @Test
  void dealPriceMustBeBelowRegularPrice() {
    UUID deal = UUID.randomUUID();
    UUID sku = UUID.randomUUID();
    when(repo.window(deal))
        .thenReturn(
            Optional.of(new TimeDealRepository.DealWindow(7L, "SCHEDULED", NOW.plusSeconds(600))));
    when(catalog.findByPublicId(sku))
        .thenReturn(
            Optional.of(
                new SkuSnapshot(9L, sku, UUID.randomUUID(), 2L, "t", "M", "B", 50_000L, true)));

    assertThatThrownBy(() -> admin.addItem(deal, new AddItemRequest(sku, 50_000L, 5, 1)))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertItem(anyLong(), anyLong(), anyLong(), anyInt(), anyInt());
  }
}
