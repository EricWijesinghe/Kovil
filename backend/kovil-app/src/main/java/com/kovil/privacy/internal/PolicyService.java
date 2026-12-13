package com.kovil.privacy.internal;

import com.kovil.privacy.api.PrivacyDtos.ConsentStatus;
import com.kovil.privacy.api.PrivacyDtos.DocumentStatus;
import com.kovil.privacy.api.PrivacyDtos.DocumentView;
import com.kovil.privacy.api.PrivacyDtos.PublishRequest;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Versioned documents (개인정보 처리방침 and terms). A change publishes a new version, which triggers
 * re-consent.
 */
@Service
public class PolicyService {

  /** Buyer documents: shown at signup and tracked for re-consent. */
  static final Set<String> CUSTOMER_KINDS = Set.of("TERMS", "PRIVACY_POLICY", "MARKETING");

  /** Seller terms screen documents; consent itself is recorded by the seller module. */
  static final Set<String> SELLER_KINDS =
      Set.of("SELLER_TERMS", "SELLER_PERSONAL_DATA", "SELLER_MARKETING");

  static final Set<String> KINDS =
      Set.of(
          "TERMS",
          "PRIVACY_POLICY",
          "MARKETING",
          "SELLER_TERMS",
          "SELLER_PERSONAL_DATA",
          "SELLER_MARKETING");

  private final LegalDocumentRepository documents;
  private final AcceptanceRepository acceptances;
  private final Clock clock;
  private final String breachRunbookUrl;

  public PolicyService(
      LegalDocumentRepository documents,
      AcceptanceRepository acceptances,
      Clock clock,
      @Value("${kovil.privacy.breach-runbook-url:}") String breachRunbookUrl) {
    this.documents = documents;
    this.acceptances = acceptances;
    this.clock = clock;
    this.breachRunbookUrl = breachRunbookUrl;
  }

  public List<DocumentView> current() {
    return current(Audience.CUSTOMER);
  }

  /** Who reads a document set: buyers (signup, settings) or sellers (terms screen). */
  public enum Audience {
    CUSTOMER,
    SELLER
  }

  /** Current documents for one audience; empty when none has been published yet. */
  public List<DocumentView> current(Audience audience) {
    Set<String> kinds = audience == Audience.SELLER ? SELLER_KINDS : CUSTOMER_KINDS;
    return documents.current(clock.instant(), kinds).stream().map(PolicyService::view).toList();
  }

  public List<DocumentView> all() {
    return documents.all().stream().map(PolicyService::view).toList();
  }

  public ConsentStatus status(long userId) {
    Set<UUID> accepted = acceptances.acceptedDocumentIds(userId);
    List<DocumentStatus> rows =
        documents.current(clock.instant(), CUSTOMER_KINDS).stream()
            .map(
                d ->
                    new DocumentStatus(
                        d.id(), d.kind(), d.version(), d.required(), accepted.contains(d.id())))
            .toList();
    boolean reconsent = rows.stream().anyMatch(r -> r.required() && !r.accepted());
    return new ConsentStatus(rows, reconsent, breachRunbookUrl);
  }

  public DocumentView publish(UUID actor, PublishRequest request) {
    if (!KINDS.contains(request.kind())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Unknown kind");
    }
    LegalDocument doc =
        new LegalDocument(
            Ids.newUuidV7(),
            request.kind(),
            request.version(),
            request.title(),
            request.body(),
            request.required(),
            request.effectiveAt());
    try {
      documents.insert(doc, actor);
    } catch (DuplicateKeyException e) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.VALIDATION_FAILED, "Version already published");
    }
    return view(doc);
  }

  static DocumentView view(LegalDocument d) {
    return new DocumentView(
        d.id(), d.kind(), d.version(), d.title(), d.body(), d.required(), d.effectiveAt());
  }
}
