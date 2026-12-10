package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerNoticeDtos.NoticeView;
import com.kovil.seller.api.SellerPenaltyEvents.SellerCommissionNoticed;
import com.kovil.seller.api.SellerPenaltyEvents.SellerWarningIssued;
import com.kovil.shared.web.ApiException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerPenaltyServiceTest {

  private static final long SELLER = 7L;
  private static final Instant NOW = Instant.parse("2027-01-31T00:00:00Z");
  private static final Instant WINDOW_START = NOW.minus(Duration.ofDays(30));

  private final SellerPenaltyRepository repo = mock(SellerPenaltyRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final SellerPenaltyService service = new SellerPenaltyService(repo, events);

  @Test
  void breachingSellerGetsOneWarningAndANotice() {
    when(repo.soldOutRates(WINDOW_START))
        .thenReturn(List.of(new SellerPenaltyRepository.SoldOutRate(SELLER, 100, 11)));
    when(repo.countWarningsSince(SELLER, Instant.EPOCH)).thenReturn(1L);

    assertThat(service.evaluate(NOW)).isEqualTo(1);

    verify(repo).insertPenalty(SELLER, "SOLD_OUT_WARNING", NOW, null);
    verify(events).publishEvent(new SellerWarningIssued(SELLER, 1L, NOW));
  }

  @Test
  void sellerAtTheLimitIsNotWarned() {
    when(repo.soldOutRates(WINDOW_START))
        .thenReturn(List.of(new SellerPenaltyRepository.SoldOutRate(SELLER, 100, 10)));

    assertThat(service.evaluate(NOW)).isZero();
    verify(repo, never()).insertPenalty(anyLong(), any(), any(), any());
  }

  @Test
  void oneWarningPerWindowEvenWhileBreaching() {
    when(repo.soldOutRates(WINDOW_START))
        .thenReturn(List.of(new SellerPenaltyRepository.SoldOutRate(SELLER, 20, 5)));
    when(repo.warnedSince(SELLER, WINDOW_START)).thenReturn(true);

    assertThat(service.evaluate(NOW)).isZero();
    verify(repo, never()).insertPenalty(anyLong(), any(), any(), any());
  }

  @Test
  void thirdWarningStartsFourteenDayExposureBlock() {
    when(repo.soldOutRates(WINDOW_START))
        .thenReturn(List.of(new SellerPenaltyRepository.SoldOutRate(SELLER, 20, 5)));
    when(repo.lastBlockAt(SELLER)).thenReturn(Optional.empty());
    when(repo.countWarningsSince(SELLER, Instant.EPOCH)).thenReturn(3L);
    when(repo.blockActive(SELLER, NOW)).thenReturn(false);

    service.evaluate(NOW);

    verify(repo).insertPenalty(SELLER, "EXPOSURE_BLOCK", NOW, NOW.plus(Duration.ofDays(14)));
  }

  @Test
  void warningsBeforeAnExpiredBlockDoNotCountAgain() {
    Instant lastBlock = NOW.minus(Duration.ofDays(20));
    when(repo.soldOutRates(WINDOW_START))
        .thenReturn(List.of(new SellerPenaltyRepository.SoldOutRate(SELLER, 20, 5)));
    when(repo.lastBlockAt(SELLER)).thenReturn(Optional.of(lastBlock));
    when(repo.countWarningsSince(SELLER, lastBlock)).thenReturn(1L);

    service.evaluate(NOW);

    verify(repo, never()).insertPenalty(anyLong(), eq("EXPOSURE_BLOCK"), any(), any());
  }

  @Test
  void commissionNoticeBelowThirtyDaysLeadIsRejected() {
    assertThatThrownBy(
            () ->
                service.publishCommission(new BigDecimal("12"), NOW.plus(Duration.ofDays(29)), NOW))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insertNotice(any(), any(), any(), any());
  }

  @Test
  void commissionNoticeIsStoredAndAnnouncedToAllSellers() {
    Instant effective = NOW.plus(Duration.ofDays(30));
    when(repo.sellerIds()).thenReturn(List.of(3L, 9L));

    NoticeView notice = service.publishCommission(new BigDecimal("12"), effective, NOW);

    assertThat(notice.kind()).isEqualTo("COMMISSION_CHANGE");
    verify(repo).insertNotice(notice.id(), "COMMISSION_CHANGE", new BigDecimal("12"), effective);
    verify(events)
        .publishEvent(
            new SellerCommissionNoticed(
                notice.id(), new BigDecimal("12"), effective, List.of(3L, 9L)));
  }
}
