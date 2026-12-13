package com.kovil.seller.internal;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.seller.api.SellerDtos.DocumentView;
import com.kovil.seller.internal.SellerRepository.DocumentRow;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records which media upload answers each onboarding document. The bytes live in the media module;
 * this only checks ownership and readiness through MediaApi, then points the document type at it. A
 * rejected application stays open for document fixes until the applicant reapplies.
 */
@Service
public class SellerDocumentService {

  static final Set<String> DOC_TYPES = Set.of("BUSINESS_REG", "SALES_REG");

  private final SellerRepository repo;
  private final MediaApi media;

  public SellerDocumentService(SellerRepository repo, MediaApi media) {
    this.repo = repo;
    this.media = media;
  }

  @Transactional
  public void attach(long userId, String docType, UUID mediaId) {
    requireDocType(docType);
    if (mediaId == null) {
      throw SellerErrors.invalid("mediaId");
    }
    boolean fixable =
        repo.findLatestByUser(userId)
            .map(a -> a.status().isOpen() || a.status() == SellerApplicationStatus.REJECTED)
            .orElse(false);
    if (!fixable) {
      throw SellerErrors.conflict(SellerErrors.NO_OPEN_APPLICATION, "No open application");
    }
    media.requireReadyOwned(userId, MediaPurpose.SELLER_DOC, List.of(mediaId));
    repo.upsertDocument(userId, docType, mediaId);
  }

  @Transactional(readOnly = true)
  public List<DocumentView> mine(long userId) {
    return repo.documentsOf(userId).stream().map(SellerDocumentService::view).toList();
  }

  /** Admin refusal of one document of an open application; the reason goes to the applicant. */
  @Transactional
  public void rejectDocument(UUID applicationId, String docType, String rawReason) {
    requireDocType(docType);
    String reason = SellerService.requireReason(rawReason);
    ApplicationRow app = repo.lockByPublicId(applicationId).orElseThrow(SellerErrors::notFound);
    if (!app.status().isOpen()) {
      throw SellerErrors.conflict(SellerErrors.NO_OPEN_APPLICATION, "Application is decided");
    }
    if (!repo.rejectDocument(app.fields().userId(), docType, reason)) {
      throw SellerErrors.notFound();
    }
  }

  private static void requireDocType(String docType) {
    if (docType == null || !DOC_TYPES.contains(docType)) {
      throw SellerErrors.invalid("docType");
    }
  }

  private static DocumentView view(DocumentRow row) {
    return new DocumentView(row.docType(), row.mediaId(), row.rejectReason());
  }
}
