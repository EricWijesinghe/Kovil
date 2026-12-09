package com.kovil.trust.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.trust.api.ProductTakedownRequested;
import com.kovil.trust.api.SanctionKind;
import com.kovil.trust.api.TrustDtos.ReportDecision;
import com.kovil.trust.api.TrustDtos.ReportDecisionRequest;
import com.kovil.trust.api.TrustDtos.ReportStatus;
import com.kovil.trust.api.TrustDtos.SubjectType;
import com.kovil.trust.api.TrustReason;
import com.kovil.trust.internal.TrustReportRepository.ReportRow;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class TrustReportProductRemovalTest {

  private static final UUID REPORT = UUID.randomUUID();
  private static final UUID PRODUCT = UUID.randomUUID();
  private static final Actor STAFF = new Actor(7L, Set.of());

  private final TrustReportRepository reports = mock(TrustReportRepository.class);
  private final TrustSanctionService sanctions = mock(TrustSanctionService.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final TrustReportService service =
      new TrustReportService(
          reports,
          mock(TrustSubjects.class),
          sanctions,
          mock(TrustAudit.class),
          Clock.fixed(Instant.parse("2026-12-09T00:00:00Z"), ZoneOffset.UTC),
          events);

  @Test
  void upheldProductReportRequestsCodedTakedown() {
    stubOpenProductReport();

    service.decide(
        STAFF,
        REPORT,
        new ReportDecisionRequest(
            ReportDecision.ACTION,
            SanctionKind.LISTING_REMOVAL,
            "copied photos",
            null,
            "IMAGE_THEFT"));

    verify(events)
        .publishEvent(new ProductTakedownRequested(PRODUCT, 7L, "IMAGE_THEFT", "copied photos"));
    verify(sanctions).issue(eq(STAFF), any());
  }

  @Test
  void productRemovalWithoutCodedReasonIsRejectedBeforeAnyWrite() {
    stubOpenProductReport();

    assertThatThrownBy(
            () ->
                service.decide(
                    STAFF,
                    REPORT,
                    new ReportDecisionRequest(
                        ReportDecision.ACTION, SanctionKind.LISTING_REMOVAL, null, null, null)))
        .isInstanceOf(ApiException.class);
    verify(events, never()).publishEvent(any(Object.class));
    verify(sanctions, never()).issue(any(), any());
  }

  private void stubOpenProductReport() {
    when(reports.lock(REPORT))
        .thenReturn(
            Optional.of(
                new ReportRow(
                    REPORT,
                    3L,
                    SubjectType.PRODUCT,
                    PRODUCT,
                    11L,
                    null,
                    22L,
                    TrustReason.OTHER,
                    ReportStatus.OPEN,
                    Instant.parse("2026-12-08T00:00:00Z"))));
  }
}
