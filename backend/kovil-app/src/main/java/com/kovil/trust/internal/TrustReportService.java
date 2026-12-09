package com.kovil.trust.internal;

import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.Limit;
import com.kovil.trust.api.ProductTakedownRequested;
import com.kovil.trust.api.SanctionKind;
import com.kovil.trust.api.TrustDtos.ReportDecision;
import com.kovil.trust.api.TrustDtos.ReportDecisionRequest;
import com.kovil.trust.api.TrustDtos.ReportRequest;
import com.kovil.trust.api.TrustDtos.ReportStatus;
import com.kovil.trust.api.TrustDtos.ReportView;
import com.kovil.trust.api.TrustDtos.SubjectType;
import com.kovil.trust.internal.TrustReportRepository.ReportRow;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Customer reports and the staff queue that decides them. */
@Service
public class TrustReportService {

  private final TrustReportRepository reports;
  private final TrustSubjects subjects;
  private final TrustSanctionService sanctions;
  private final TrustAudit audit;
  private final Clock clock;
  private final ApplicationEventPublisher events;

  TrustReportService(
      TrustReportRepository reports,
      TrustSubjects subjects,
      TrustSanctionService sanctions,
      TrustAudit audit,
      Clock clock,
      ApplicationEventPublisher events) {
    this.reports = reports;
    this.subjects = subjects;
    this.sanctions = sanctions;
    this.audit = audit;
    this.clock = clock;
    this.events = events;
  }

  @Transactional
  public ReportView submit(Actor actor, ReportRequest request) {
    TrustPolicy.requireDetailForOther(request.reason(), request.detail());
    Long productId = null;
    Long userId = null;
    if (request.subjectType() == SubjectType.PRODUCT) {
      TrustSubjects.ProductRef product =
          subjects.product(request.targetPublicId()).orElseThrow(TrustErrors::notFound);
      productId = product.id();
      if (product.sellerId() == actor.userId()) {
        throw TrustErrors.invalid("Cannot report your own product");
      }
    } else {
      userId = subjects.userId(request.targetPublicId()).orElseThrow(TrustErrors::notFound);
      if (userId == actor.userId()) {
        throw TrustErrors.invalid("Cannot report yourself");
      }
    }
    if (reports.openExists(actor.userId(), request.subjectType(), productId, userId)) {
      throw TrustErrors.conflict("Report already open for this target");
    }
    Instant now = clock.instant();
    UUID id = Ids.newUuidV7();
    reports.insert(
        id,
        actor.userId(),
        request.subjectType(),
        productId,
        userId,
        request.reason(),
        request.detail(),
        now);
    audit.record(actor, "TRUST_REPORT_FILED", "trust_report", id, ReportStatus.OPEN.name());
    return new ReportView(
        id,
        request.subjectType(),
        request.targetPublicId(),
        request.reason(),
        ReportStatus.OPEN,
        now);
  }

  @Transactional(readOnly = true)
  public List<ReportView> openQueue(Integer limit) {
    return reports.openQueue(Limit.clamp(limit)).stream()
        .map(row -> TrustViews.report(row, ReportStatus.OPEN))
        .toList();
  }

  /** DISMISS closes the report. ACTION issues the sanction and closes the report. */
  @Transactional
  public ReportView decide(Actor actor, UUID id, ReportDecisionRequest request) {
    ReportRow row = reports.lock(id).orElseThrow(TrustErrors::notFound);
    if (row.status() != ReportStatus.OPEN) {
      throw TrustErrors.conflict("Report already decided");
    }
    Instant now = clock.instant();
    if (request.decision() == ReportDecision.DISMISS) {
      return close(actor, row, ReportStatus.DISMISSED, now);
    }
    if (request.kind() == null) {
      throw TrustErrors.invalid("kind is required to action a report");
    }
    String reason = request.reason() == null ? "Upheld report: " + row.reason() : request.reason();
    if (row.subjectType() == SubjectType.PRODUCT
        && request.kind() == SanctionKind.LISTING_REMOVAL) {
      if (request.takedownReason() == null) {
        throw TrustErrors.invalid("takedownReason is required to remove a product");
      }
      events.publishEvent(
          new ProductTakedownRequested(
              row.targetPublicId(), actor.userId(), request.takedownReason(), request.reason()));
    }
    sanctions.issue(
        actor,
        new NewSanction(
            row.subjectType(),
            ownerOf(row),
            row.productId(),
            request.kind(),
            reason,
            id,
            null,
            request.expiresAt()));
    return close(actor, row, ReportStatus.ACTIONED, now);
  }

  private ReportView close(Actor actor, ReportRow row, ReportStatus status, Instant now) {
    reports.resolve(row.id(), status, actor.userId(), now);
    audit.record(actor, "TRUST_REPORT_DECIDED", "trust_report", row.id(), status.name());
    return TrustViews.report(row, status);
  }

  /** Product reports sanction the seller; user reports sanction the reported account. */
  private static long ownerOf(ReportRow row) {
    return row.subjectType() == SubjectType.PRODUCT ? row.sellerId() : row.targetUserId();
  }
}
