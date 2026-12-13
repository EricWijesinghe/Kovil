package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.order.api.OrderDtos.TrackingAnomalyItem;
import com.kovil.order.api.TrackingAnomalyType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TrackingAnomalyServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

  @Test
  void countsEveryCategoryAndZeroesTheClearOnes() {
    TrackingAnomalyRepository repo = mock(TrackingAnomalyRepository.class);
    // Paid Tue 2026-12-01 10:00 KST with no invoice: past its two business days.
    TrackingFacts unentered =
        new TrackingFacts(
            UUID.randomUUID(),
            "KV-1",
            7L,
            OrderState.PAID,
            Instant.parse("2026-12-01T01:00:00Z"),
            null,
            null,
            null,
            false,
            0,
            null);
    // Two orders on one tracking number: duplicate, and not collected 48h after entry.
    TrackingFacts first =
        new TrackingFacts(
            UUID.randomUUID(),
            "KV-2",
            8L,
            OrderState.SHIPPED,
            Instant.parse("2026-12-01T00:00:00Z"),
            Instant.parse("2026-12-02T00:00:00Z"),
            "CJ9",
            "IN_TRANSIT",
            false,
            2,
            null);
    when(repo.facts()).thenReturn(List.of(unentered, first));
    TrackingAnomalyService service =
        new TrackingAnomalyService(repo, Clock.fixed(NOW, ZoneOffset.UTC));

    Map<TrackingAnomalyType, Long> counts = service.counts();

    assertThat(counts)
        .containsExactlyInAnyOrderEntriesOf(
            Map.of(
                TrackingAnomalyType.MISSING_ENTRY, 1L,
                TrackingAnomalyType.NOT_COLLECTED_48H, 1L,
                TrackingAnomalyType.DELIVERED_NO_COLLECTION, 0L,
                TrackingAnomalyType.DUPLICATE_TRACKING, 1L));
  }

  @Test
  void rowsCarryShopNameAndCarrier() {
    TrackingAnomalyRepository repo = mock(TrackingAnomalyRepository.class);
    TrackingFacts duplicate =
        new TrackingFacts(
            UUID.randomUUID(),
            "KV-3",
            9L,
            OrderState.SHIPPED,
            Instant.parse("2026-12-01T00:00:00Z"),
            Instant.parse("2026-12-02T00:00:00Z"),
            "512003318842",
            "IN_TRANSIT",
            false,
            2,
            null,
            "하루뷰티",
            "HANJIN");
    when(repo.facts()).thenReturn(List.of(duplicate));
    TrackingAnomalyService service =
        new TrackingAnomalyService(repo, Clock.fixed(NOW, ZoneOffset.UTC));

    TrackingAnomalyItem row = service.list(TrackingAnomalyType.DUPLICATE_TRACKING).getFirst();

    assertThat(row.shopName()).isEqualTo("하루뷰티");
    assertThat(row.carrierCode()).isEqualTo("HANJIN");
  }
}
