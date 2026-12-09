package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.chat.api.ChatEvents.ResponseDelayed;
import com.kovil.seller.api.SellerEvents.WarningIssued;
import com.kovil.seller.internal.SellerPenaltyRepository.SoldOutCount;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerPenaltyServiceTest {

  private static final long SELLER = 7L;
  private static final Instant NOW = Instant.parse("2027-03-09T00:00:00Z");

  private SellerPenaltyRepository repo;
  private ApplicationEventPublisher events;
  private SellerPenaltyService service;

  @BeforeEach
  void setUp() {
    repo = mock(SellerPenaltyRepository.class);
    events = mock(ApplicationEventPublisher.class);
    service = new SellerPenaltyService(repo, events, Clock.fixed(NOW, ZoneOffset.UTC));
    when(repo.activeExposureBlockUntil(SELLER, NOW)).thenReturn(null);
  }

  @Test
  void firstWarningIsRecordedWithoutExposureBlock() {
    when(repo.countWarnings(SELLER)).thenReturn(1L);

    service.issue(SELLER, SellerPenaltyRepository.RESPONSE_DELAY, NOW);

    verify(repo).insertWarning(SELLER, SellerPenaltyRepository.RESPONSE_DELAY, NOW);
    verify(repo, never()).insertExposureBlock(anyLong(), any(), any());
    verify(events).publishEvent(new WarningIssued(SELLER, 1));
  }

  @Test
  void thirdCumulativeWarningOpensFourteenDayExposureBlock() {
    when(repo.countWarnings(SELLER)).thenReturn(3L);

    service.issue(SELLER, SellerPenaltyRepository.SOLD_OUT, NOW);

    verify(repo).insertExposureBlock(SELLER, NOW, NOW.plusSeconds(14L * 24 * 3600));
  }

  @Test
  void activeBlockIsNotExtendedByAnotherWarning() {
    Instant until = NOW.plusSeconds(3600);
    when(repo.countWarnings(SELLER)).thenReturn(4L);
    when(repo.activeExposureBlockUntil(SELLER, NOW)).thenReturn(until);

    service.issue(SELLER, SellerPenaltyRepository.RESPONSE_DELAY, NOW);

    verify(repo, never()).insertExposureBlock(anyLong(), any(), any());
  }

  @Test
  void responseDelayBreachBecomesAWarning() {
    when(repo.countWarnings(SELLER)).thenReturn(1L);

    service.onResponseDelayed(new ResponseDelayed(UUID.randomUUID(), SELLER, NOW));

    verify(repo).insertWarning(SELLER, SellerPenaltyRepository.RESPONSE_DELAY, NOW);
  }

  @Test
  void sweepWarnsOnlySellersAboveFivePercentOncePerWindow() {
    long over = 8L;
    long under = 9L;
    long alreadyWarned = 11L;
    when(repo.soldOutCounts(any()))
        .thenReturn(
            List.of(
                new SoldOutCount(SELLER, over, 100),
                new SoldOutCount(under, 5, 100),
                new SoldOutCount(alreadyWarned, 10, 100)));
    when(repo.hasWarningSince(eq(alreadyWarned), eq(SellerPenaltyRepository.SOLD_OUT), any()))
        .thenReturn(true);
    when(repo.countWarnings(SELLER)).thenReturn(1L);

    int written = service.sweepSoldOut(NOW);

    assertThat(written).isEqualTo(1);
    verify(repo).insertWarning(SELLER, SellerPenaltyRepository.SOLD_OUT, NOW);
    verify(repo, never()).insertWarning(eq(under), any(), any());
  }
}
