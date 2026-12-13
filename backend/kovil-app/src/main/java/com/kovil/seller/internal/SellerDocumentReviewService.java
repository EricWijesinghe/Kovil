package com.kovil.seller.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.seller.api.SellerDtos.AdminApplicationView;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Per-document rejection (A-02, S-02). The reviewer rejects one uploaded document with a reason
 * that the applicant sees next to that slot. An open application moves to REJECTED with that
 * reason; the applicant re-uploads the document, which clears its rejection, and then reapplies.
 * The latest REJECTED application can take further document rejections so a reviewer can flag
 * several documents.
 */
@Service
public class SellerDocumentReviewService {

  static final String REJECT_ACTION = "seller.document.reject";
  private static final String TARGET_TYPE = "seller_application";

  private final SellerRepository repo;
  private final AuditWriter audit;
  private final SellerService views;

  public SellerDocumentReviewService(
      SellerRepository repo, AuditWriter audit, SellerService views) {
    this.repo = repo;
    this.audit = audit;
    this.views = views;
  }

  @Transactional
  public AdminApplicationView reject(
      Actor reviewer, UUID applicationId, String docType, String rawReason) {
    if (docType == null || !SellerDocumentService.DOC_TYPES.contains(docType)) {
      throw SellerErrors.invalid("docType");
    }
    String reason = SellerService.requireReason(rawReason);
    ApplicationRow app = repo.lockByPublicId(applicationId).orElseThrow(SellerErrors::notFound);
    long applicant = app.fields().userId();
    requireReviewable(app, applicant);
    if (!repo.rejectDocument(applicant, docType, reason, reviewer.userId())) {
      throw SellerErrors.notFound();
    }
    if (app.status().isOpen()) {
      SellerApplicationStatus decided =
          SellerService.decide(app.status(), SellerApplicationStatus.REJECTED);
      repo.updateApplicationStatus(app.id(), decided, reviewer.userId(), reason);
    }
    // The reason can carry applicant details, so the chain records only which document it was.
    audit.append(
        new AuditEvent(
            reviewer.userId(),
            reviewer.highestRole().orElse(null),
            REJECT_ACTION,
            TARGET_TYPE,
            applicationId.toString(),
            null,
            null,
            "{\"docType\":\"" + docType + "\"}"));
    return views.adminApplicationView(
        repo.lockByPublicId(applicationId).orElseThrow(SellerErrors::notFound));
  }

  /** Open applications, and the applicant's latest REJECTED one; never APPROVED or superseded. */
  private void requireReviewable(ApplicationRow app, long applicant) {
    SellerApplicationStatus status = app.status();
    if (status.isOpen()) {
      return;
    }
    boolean latestRejected =
        status == SellerApplicationStatus.REJECTED
            && repo.findLatestByUser(applicant).map(l -> l.id() == app.id()).orElse(false);
    if (!latestRejected) {
      throw SellerErrors.illegalTransition(status.name(), SellerApplicationStatus.REJECTED.name());
    }
  }
}
