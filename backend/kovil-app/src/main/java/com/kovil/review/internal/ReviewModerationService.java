package com.kovil.review.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.review.api.ReviewDtos.ModerationRequest;
import com.kovil.review.api.ReviewDtos.ReportAction;
import com.kovil.review.api.ReviewDtos.ReportStatus;
import com.kovil.review.api.ReviewDtos.ReportView;
import com.kovil.review.api.ReviewDtos.ReviewStatus;
import com.kovil.review.api.ReviewDtos.ReviewView;
import com.kovil.review.internal.ReviewEngagementRepository.ReportRow;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorCodec;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import com.kovil.shared.web.RequestParams;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff moderation: hide or restore reviews, and resolve abuse reports. Every change is audited.
 */
@Service
public class ReviewModerationService {

  private static final String MODERATED = "REVIEW_MODERATED";
  private static final String REPORT_RESOLVED = "REVIEW_REPORT_RESOLVED";
  private static final String UPHELD_NOTE = "Hidden after an upheld abuse report";

  private final ReviewRepository reviews;
  private final ReviewStatsRepository stats;
  private final ReviewEngagementRepository engagement;
  private final AuditWriter audit;

  ReviewModerationService(
      ReviewRepository reviews,
      ReviewStatsRepository stats,
      ReviewEngagementRepository engagement,
      AuditWriter audit) {
    this.reviews = reviews;
    this.stats = stats;
    this.engagement = engagement;
    this.audit = audit;
  }

  @Transactional
  public ReviewView moderate(Actor actor, UUID reviewPublicId, ModerationRequest request) {
    if (request.status() == ReviewStatus.HIDDEN && isBlank(request.reason())) {
      throw ReviewErrors.invalid("A reason is required to hide a review");
    }
    ReviewRow row = reviews.lockByPublicId(reviewPublicId).orElseThrow(ReviewErrors::notFound);
    String note = request.status() == ReviewStatus.HIDDEN ? request.reason() : null;
    ReviewRow after = setStatus(row, request.status(), note);
    audit(actor, MODERATED, reviewPublicId, row.status(), after.status());
    return reviews.view(after);
  }

  /** Open reports, oldest first. Each entry carries the review it points at. */
  @Transactional(readOnly = true)
  public CursorPage<ReportView> openReports(String cursor, Integer limit) {
    int size = Limit.clamp(limit);
    Long decoded = RequestParams.longCursor(CursorCodec.decode(cursor));
    long after = decoded == null ? 0L : decoded;
    List<ReportRow> rows = engagement.listOpen(after, size + 1);
    CursorPage<ReportRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(reportViews(page.items()), page.nextCursor());
  }

  /** UPHOLD hides the reported review; DISMISS leaves it published. Either closes the report. */
  @Transactional
  public void resolve(Actor actor, UUID reportPublicId, ReportAction action) {
    ReportRow report = engagement.lockReport(reportPublicId).orElseThrow(ReviewErrors::notFound);
    if (report.status() != ReportStatus.OPEN) {
      throw ReviewErrors.reportResolved();
    }
    if (action == ReportAction.UPHOLD) {
      ReviewRow row = reviews.lockById(report.reviewId()).orElseThrow(ReviewErrors::notFound);
      ReviewRow after = setStatus(row, ReviewStatus.HIDDEN, UPHELD_NOTE);
      audit(actor, MODERATED, row.publicId(), row.status(), after.status());
      engagement.resolve(report.id(), ReportStatus.UPHELD, actor.userId());
      audit(actor, REPORT_RESOLVED, report.publicId(), ReportStatus.OPEN, ReportStatus.UPHELD);
    } else {
      engagement.resolve(report.id(), ReportStatus.DISMISSED, actor.userId());
      audit(actor, REPORT_RESOLVED, report.publicId(), ReportStatus.OPEN, ReportStatus.DISMISSED);
    }
  }

  /** Batches the reviews and their media, so a page costs a fixed number of queries. */
  private List<ReportView> reportViews(List<ReportRow> items) {
    List<Long> reviewIds = items.stream().map(ReportRow::reviewId).distinct().toList();
    Map<Long, ReviewRow> byId = reviews.findAllByIds(reviewIds);
    List<ReviewRow> reviewRows =
        items.stream().map(r -> Optional.ofNullable(byId.get(r.reviewId())).orElseThrow()).toList();
    List<ReviewView> reviewViews = reviews.views(reviewRows);
    return IntStream.range(0, items.size())
        .mapToObj(
            i -> {
              ReportRow report = items.get(i);
              return new ReportView(
                  report.publicId(),
                  reviewViews.get(i),
                  report.reason(),
                  report.detail(),
                  report.status(),
                  report.createdAt());
            })
        .toList();
  }

  /** Moves the aggregates by the status delta, so hidden reviews stop counting at once. */
  private ReviewRow setStatus(ReviewRow row, ReviewStatus status, String note) {
    reviews.updateStatus(row.id(), status, note);
    ReviewRow after = reviews.findById(row.id()).orElseThrow();
    stats.move(row.productId(), ReviewStats.of(row), ReviewStats.of(after));
    return after;
  }

  private void audit(Actor actor, String action, UUID target, Object before, Object after) {
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            "review",
            target.toString(),
            null,
            "{\"status\":\"" + before + "\"}",
            "{\"status\":\"" + after + "\"}"));
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
