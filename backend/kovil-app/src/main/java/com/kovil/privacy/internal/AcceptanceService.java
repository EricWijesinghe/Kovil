package com.kovil.privacy.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records acceptance of the current document versions. Every required document must be included.
 */
@Service
public class AcceptanceService {

  public static final String SIGNUP = "SIGNUP";
  public static final String SETTINGS = "SETTINGS";
  public static final String RECONSENT = "RECONSENT";

  private final LegalDocumentRepository documents;
  private final AcceptanceRepository acceptances;
  private final Clock clock;

  public AcceptanceService(
      LegalDocumentRepository documents, AcceptanceRepository acceptances, Clock clock) {
    this.documents = documents;
    this.acceptances = acceptances;
    this.clock = clock;
  }

  @Transactional
  public void accept(long userId, Collection<UUID> documentIds, String source) {
    List<LegalDocument> current = documents.current(clock.instant(), PolicyService.CUSTOMER_KINDS);
    Set<UUID> currentIds = new HashSet<>();
    current.forEach(d -> currentIds.add(d.id()));
    Set<UUID> requested = new HashSet<>(documentIds);
    if (!currentIds.containsAll(requested)) {
      throw invalid("Document version is not current");
    }
    boolean missingRequired =
        current.stream().anyMatch(d -> d.required() && !requested.contains(d.id()));
    if (missingRequired) {
      throw invalid("Required documents not accepted");
    }
    requested.forEach(id -> acceptances.insert(userId, id, source, clock.instant()));
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }
}
