package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ReturnAutoRefundJobTest {

  private static final Instant NOW = Instant.parse("2027-03-05T00:00:00Z");
  private static final Instant ARRIVED = Instant.parse("2027-03-01T01:00:00Z");

  private final ReturnAutoRefundService service = mock(ReturnAutoRefundService.class);
  private final ReturnAutoRefundJob job =
      new ReturnAutoRefundJob(service, Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void oneFailingRefundDoesNotBlockTheRestOfTheBatch() {
    UUID failing = UUID.randomUUID();
    UUID ok = UUID.randomUUID();
    when(service.duePage(eq(NOW), isNull()))
        .thenReturn(
            List.of(
                new ReturnRepository.Arrival(failing, ARRIVED),
                new ReturnRepository.Arrival(ok, ARRIVED)));
    when(service.refundIfDue(failing, NOW)).thenThrow(new IllegalStateException("PG down"));
    when(service.refundIfDue(ok, NOW)).thenReturn(true);

    int refunded = job.refundDue();

    assertThat(refunded).isEqualTo(1);
    verify(service).refundIfDue(ok, NOW);
  }

  @Test
  void aFullPageOfFailingRowsDoesNotStarveTheNextPage() {
    List<ReturnRepository.Arrival> poisoned =
        IntStream.range(0, ReturnAutoRefundService.BATCH)
            .mapToObj(i -> new ReturnRepository.Arrival(UUID.randomUUID(), ARRIVED))
            .toList();
    UUID later = UUID.randomUUID();
    when(service.duePage(eq(NOW), isNull())).thenReturn(poisoned);
    when(service.duePage(NOW, poisoned.get(poisoned.size() - 1)))
        .thenReturn(List.of(new ReturnRepository.Arrival(later, ARRIVED)));
    poisoned.forEach(
        a -> when(service.refundIfDue(a.id(), NOW)).thenThrow(new IllegalStateException("bad")));
    when(service.refundIfDue(later, NOW)).thenReturn(true);

    assertThat(job.refundDue()).isEqualTo(1);
    verify(service).refundIfDue(eq(later), any());
  }
}
