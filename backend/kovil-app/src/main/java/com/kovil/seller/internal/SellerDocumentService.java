package com.kovil.seller.internal;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records which media upload answers each onboarding document. The bytes live in the media module;
 * this only checks ownership and readiness through MediaApi, then points the document type at it.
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
    if (docType == null || !DOC_TYPES.contains(docType)) {
      throw SellerErrors.invalid("docType");
    }
    if (mediaId == null) {
      throw SellerErrors.invalid("mediaId");
    }
    if (!canAttach(userId)) {
      throw SellerErrors.conflict(
          SellerErrors.NO_OPEN_APPLICATION, "No open or rejected application");
    }
    media.requireReadyOwned(userId, MediaPurpose.SELLER_DOC, List.of(mediaId));
    repo.upsertDocument(userId, docType, mediaId);
  }

  /**
   * Open applications accept documents; a rejected one accepts corrected documents before
   * resubmitting.
   */
  private boolean canAttach(long userId) {
    return repo.findLatestByUser(userId)
        .map(ApplicationRow::status)
        .filter(s -> s.isOpen() || s == SellerApplicationStatus.REJECTED)
        .isPresent();
  }
}
