package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReturnAutoRefundJobTest {

  private static final Instant NOW = Instant.parse("2027-03-05T00:00:00Z");

  private final ReturnAutoRefundService service = mock(ReturnAutoRefundService.class);
  private final ReturnAutoRefundJob job =
      new ReturnAutoRefundJob(service, Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void oneFailingRefundDoesNotBlockTheRestOfTheBatch() {
    UUID failing = UUID.randomUUID();
    UUID ok = UUID.randomUUID();
    when(service.dueIds(NOW)).thenReturn(List.of(failing, ok));
    when(service.refundIfDue(failing, NOW)).thenThrow(new IllegalStateException("PG down"));
    when(service.refundIfDue(ok, NOW)).thenReturn(true);

    int refunded = job.refundDue();

    assertThat(refunded).isEqualTo(1);
    verify(service).refundIfDue(ok, NOW);
  }
}
