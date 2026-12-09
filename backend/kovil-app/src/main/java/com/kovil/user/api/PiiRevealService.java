package com.kovil.user.api;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.user.api.UserDtos.ContactReveal;
import com.kovil.user.internal.UserRepository;
import com.kovil.user.internal.UserRepository.EncryptedContacts;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reveals unmasked contact fields for support. The audit row commits with the reveal: if the audit
 * write fails, nothing is returned.
 */
@Service
public class PiiRevealService {

  static final String ACTION = "PII_REVEAL";
  private static final JsonMapper JSON = JsonMapper.builder().build();
  static final String TARGET_TYPE = "user";

  private final UserRepository users;
  private final FieldCipher cipher;
  private final AuditWriter audit;
  private final StepUpVerifier stepUp;

  public PiiRevealService(
      UserRepository users, FieldCipher cipher, AuditWriter audit, StepUpVerifier stepUp) {
    this.users = users;
    this.cipher = cipher;
    this.audit = audit;
    this.stepUp = stepUp;
  }

  @Transactional
  public ContactReveal reveal(
      Actor actor, UUID target, RevealPurpose purpose, String reason, String stepUpToken) {
    if (!stepUp.consume(actor, stepUpToken)) {
      throw new ProblemException(
          HttpStatus.PRECONDITION_FAILED, ProblemException.STEP_UP_REQUIRED, "step-up required");
    }
    EncryptedContacts row =
        users
            .findEncryptedContacts(target)
            .orElseThrow(() -> ProblemException.notFound("User not found"));
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            ACTION,
            TARGET_TYPE,
            target.toString(),
            null,
            null,
            auditText(purpose, reason)));
    return new ContactReveal(decrypt(row.emailEnc()), decrypt(row.phoneEnc()));
  }

  /** Audit after-state is jsonb, so the purpose and free text are written as a JSON object. */
  static String auditText(RevealPurpose purpose, String reason) {
    String label = purpose == null ? "UNSPECIFIED" : purpose.name();
    return JSON.writeValueAsString(new RevealAudit(label, reason));
  }

  private record RevealAudit(String purpose, String reason) {}

  private String decrypt(byte[] envelope) {
    return envelope == null ? null : cipher.decrypt(envelope);
  }
}
