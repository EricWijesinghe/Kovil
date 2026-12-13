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
import com.kovil.shared.web.ApiException;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff view of a seller's KYC document. Requires a fresh step-up (MFA) token, returns a presigned
 * URL of at most five minutes, and appends an audit row in the same transaction, so a failed audit
 * returns no link. A not-found answer commits: the step-up token stays spent and the miss is
 * audited, so one token cannot probe ids or document types unseen.
 */
@Service
public class KycDocumentService {

  static final String ACTION = "KYC_DOCUMENT_VIEW";
  static final String ACTION_DENIED = "KYC_DOCUMENT_VIEW_NOT_FOUND";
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
  @Transactional(noRollbackFor = ApiException.class)
  public KycDocumentLink viewForSeller(
      Actor actor, UUID sellerPublicId, String docType, String stepUpToken) {
    requireStepUp(actor, stepUpToken);
    return auditingMisses(
        actor,
        TARGET_SELLER,
        sellerPublicId,
        docType,
        () -> {
          ProfileRow seller =
              repo.findProfileByPublicId(sellerPublicId).orElseThrow(SellerErrors::notFound);
          return view(actor, seller.userId(), TARGET_SELLER, sellerPublicId, docType);
        });
  }

  /** An application, addressed by its public id; works before any seller profile exists. */
  @Transactional(noRollbackFor = ApiException.class)
  public KycDocumentLink viewForApplication(
      Actor actor, UUID applicationPublicId, String docType, String stepUpToken) {
    requireStepUp(actor, stepUpToken);
    return auditingMisses(
        actor,
        TARGET_APPLICATION,
        applicationPublicId,
        docType,
        () -> {
          long userId =
              repo.applicationUserId(applicationPublicId).orElseThrow(SellerErrors::notFound);
          return view(actor, userId, TARGET_APPLICATION, applicationPublicId, docType);
        });
  }

  /** Records a not-found answer (after the token was spent) and rethrows it. */
  private KycDocumentLink auditingMisses(
      Actor actor,
      String targetType,
      UUID targetId,
      String docType,
      Supplier<KycDocumentLink> body) {
    try {
      return body.get();
    } catch (ApiException e) {
      String type = KycDocType.parse(docType).map(Enum::name).orElse("UNKNOWN");
      audit.append(
          event(actor, ACTION_DENIED, targetType, targetId, "{\"docType\":\"" + type + "\"}"));
      throw e;
    }
  }

  private static AuditEvent event(
      Actor actor, String action, String targetType, UUID targetId, String after) {
    return new AuditEvent(
        actor.userId(),
        actor.highestRole().orElse(null),
        action,
        targetType,
        targetId.toString(),
        null,
        null,
        after);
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
      Actor actor, long userId, String targetType, UUID targetId, String docType) {
    KycDocType type = KycDocType.parse(docType).orElseThrow(SellerErrors::notFound);
    UUID mediaId = repo.kycDocumentMediaId(userId, type.name()).orElseThrow(SellerErrors::notFound);
    ReviewUrl link =
        media
            .signedReviewUrl(userId, MediaPurpose.SELLER_DOC, mediaId)
            .orElseThrow(SellerErrors::notFound);
    audit.append(
        event(
            actor,
            ACTION,
            targetType,
            targetId,
            "{\"docType\":\""
                + type.name()
                + "\",\"mediaId\":\""
                + mediaId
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
