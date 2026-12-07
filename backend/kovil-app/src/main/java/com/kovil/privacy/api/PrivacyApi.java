package com.kovil.privacy.api;

import com.kovil.privacy.internal.AcceptanceService;
import com.kovil.privacy.internal.TransferRegister;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Facade for other modules: signup consent capture and the 국외이전 gate for AI calls. */
@Service
public class PrivacyApi {

  private final AcceptanceService acceptances;
  private final TransferRegister transfers;

  public PrivacyApi(AcceptanceService acceptances, TransferRegister transfers) {
    this.acceptances = acceptances;
    this.transfers = transfers;
  }

  /**
   * Records signup acceptance. Throws VALIDATION_FAILED unless every required current document is
   * included.
   */
  public void acceptAtSignup(long userId, Set<UUID> documentIds) {
    acceptances.accept(userId, documentIds, AcceptanceService.SIGNUP);
  }

  /**
   * True only after the AI cross-region transfer is disclosed (PIPA art. 28-8). AI callers must
   * check this.
   */
  public boolean crossRegionAiAllowed() {
    return transfers.crossRegionAiAllowed();
  }
}
