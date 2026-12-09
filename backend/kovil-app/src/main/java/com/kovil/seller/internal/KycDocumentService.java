package com.kovil.seller.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaApi.ReviewUrl;
import com.kovil.media.api.MediaPurpose;
import com.kovil.seller.api.SellerDtos.KycDocumentLink;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff view of a seller's KYC document. Requires a fresh step-up (MFA) token, returns a presigned
 * URL of at most five minutes, and appends an audit row in the same transaction, so a failed audit
 * returns no link.
 */
@Service
public class KycDocumentService {

  static final String ACTION = "KYC_DOCUMENT_VIEW";
  static final String TARGET_SELLER = "seller";
  static final String TARGET_APPLICATION = "seller_application";

  private final SellerRepository repo;
  private final MediaApi media;
  private final AuditWriter audit;
  private final StepUpVerifier stepUp;

  public KycDocumentService(
      SellerRepository repo, MediaApi media, AuditWriter audit, StepUpVerifier stepUp) {
    this.repo = repo;
    this.media = media;
    this.audit = audit;
    this.stepUp = stepUp;
  }

  /** A seller who has an approved profile, addressed by the seller's public id. */
  @Transactional
  public KycDocumentLink viewForSeller(
      Actor actor, UUID sellerPublicId, String docType, String stepUpToken) {
    requireStepUp(actor, stepUpToken);
    ProfileRow seller =
        repo.findProfileByPublicId(sellerPublicId).orElseThrow(SellerErrors::notFound);
    return view(actor, seller.userId(), TARGET_SELLER, sellerPublicId, docType, stepUpToken);
  }

  /** An application, addressed by its public id; works before any seller profile exists. */
  @Transactional
  public KycDocumentLink viewForApplication(
      Actor actor, UUID applicationPublicId, String docType, String stepUpToken) {
    requireStepUp(actor, stepUpToken);
    long userId = repo.applicationUserId(applicationPublicId).orElseThrow(SellerErrors::notFound);
    return view(actor, userId, TARGET_APPLICATION, applicationPublicId, docType, stepUpToken);
  }

  /**
   * Runs before any lookup, so a caller without a fresh token learns nothing about which ids exist.
   */
  private void requireStepUp(Actor actor, String stepUpToken) {
    if (!stepUp.consume(actor, stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED, ProblemException.STEP_UP_REQUIRED, "step-up required");
    }
  }

  private KycDocumentLink view(
      Actor actor,
      long userId,
      String targetType,
      UUID targetId,
      String docType,
      String stepUpToken) {
    KycDocType type = KycDocType.parse(docType).orElseThrow(SellerErrors::notFound);
    UUID mediaId = repo.kycDocumentMediaId(userId, type.name()).orElseThrow(SellerErrors::notFound);
    ReviewUrl link =
        media
            .signedReviewUrl(userId, MediaPurpose.SELLER_DOC, mediaId)
            .orElseThrow(SellerErrors::notFound);
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            ACTION,
            targetType,
            targetId.toString(),
            null,
            null,
            "{\"docType\":\""
                + type.name()
                + "\",\"expiresAt\":\""
                + link.expiresAt()
                + "\",\"moderation\":\""
                + link.moderationStatus()
                + "\"}"));
    return new KycDocumentLink(type.name(), link.url(), link.expiresAt());
  }

  /** KYC document types a staff member can open; EKYC has no file. */
  enum KycDocType {
    BUSINESS_REG,
    SALES_REG;

    static Optional<KycDocType> parse(String value) {
      return Arrays.stream(values()).filter(t -> t.name().equals(value)).findFirst();
    }
  }
}
