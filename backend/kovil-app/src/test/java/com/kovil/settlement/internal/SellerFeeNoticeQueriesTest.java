package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.settlement.api.SettlementDtos.FeeNoticeView;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerFeeNoticeQueriesTest {

  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");

  @Test
  void returnsScheduledChangesAsReadAtTheClockInstant() {
    FeeNoticeRepository repository = mock(FeeNoticeRepository.class);
    FeeNoticeView notice =
        new FeeNoticeView(UUID.randomUUID(), null, 400, NOW.plusSeconds(30L * 86_400));
    when(repository.scheduledAfter(NOW)).thenReturn(List.of(notice));
    var queries = new SellerFeeNoticeQueries(repository, Clock.fixed(NOW, ZoneOffset.UTC));

    assertThat(queries.upcoming()).containsExactly(notice);
  }

  @Test
  void returnsEmptyWhenNothingIsScheduled() {
    FeeNoticeRepository repository = mock(FeeNoticeRepository.class);
    when(repository.scheduledAfter(NOW)).thenReturn(List.of());
    var queries = new SellerFeeNoticeQueries(repository, Clock.fixed(NOW, ZoneOffset.UTC));

    assertThat(queries.upcoming()).isEmpty();
  }
}
