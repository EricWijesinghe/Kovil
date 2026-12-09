package com.kovil.user.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.user.api.UserDtos.ContactReveal;
import com.kovil.user.internal.UserRepository;
import com.kovil.user.internal.UserRepository.EncryptedContacts;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PiiRevealServiceTest {

  private static final UUID TARGET = UUID.fromString("0190a000-0000-7000-8000-000000000001");
  private static final Actor SUPPORT = new Actor(7L, Set.of(Role.ADMIN));
  private static final byte[] EMAIL_ENV = {1};
  private static final byte[] PHONE_ENV = {2};

  private final UserRepository users = mock(UserRepository.class);
  private final FieldCipher cipher = mock(FieldCipher.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final StepUpVerifier stepUp = mock(StepUpVerifier.class);
  private final PiiRevealService service = new PiiRevealService(users, cipher, audit, stepUp);

  @Test
  void revealsDecryptedContactsAndAuditsReason() {
    when(stepUp.consume(SUPPORT, "token")).thenReturn(true);
    when(users.findEncryptedContacts(TARGET))
        .thenReturn(Optional.of(new EncryptedContacts(42L, EMAIL_ENV, PHONE_ENV)));
    when(cipher.decrypt(EMAIL_ENV)).thenReturn("a@example.test");
    when(cipher.decrypt(PHONE_ENV)).thenReturn("+821012345678");

    ContactReveal out =
        service.reveal(SUPPORT, TARGET, RevealPurpose.PAYMENT_REFUND, "chargeback query", "token");

    assertThat(out).isEqualTo(new ContactReveal("a@example.test", "+821012345678"));
    ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(captor.capture());
    assertThat(captor.getValue().action()).isEqualTo("PII_REVEAL");
    assertThat(captor.getValue().targetId()).isEqualTo(TARGET.toString());
    assertThat(captor.getValue().after())
        .isEqualTo("{\"purpose\":\"PAYMENT_REFUND\",\"reason\":\"chargeback query\"}");
  }

  @Test
  void missingPurposeIsAuditedAsUnspecified() {
    when(stepUp.consume(SUPPORT, "token")).thenReturn(true);
    when(users.findEncryptedContacts(TARGET))
        .thenReturn(Optional.of(new EncryptedContacts(42L, null, null)));

    service.reveal(SUPPORT, TARGET, null, "lost parcel", "token");

    ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(captor.capture());
    assertThat(captor.getValue().after())
        .isEqualTo("{\"purpose\":\"UNSPECIFIED\",\"reason\":\"lost parcel\"}");
  }

  @Test
  void withoutStepUpNothingIsRevealedOrAudited() {
    when(stepUp.consume(any(), any())).thenReturn(false);

    assertThatThrownBy(() -> service.reveal(SUPPORT, TARGET, null, "why", null))
        .isInstanceOf(ProblemException.class);
    verify(users, never()).findEncryptedContacts(any());
    verify(audit, never()).append(any());
  }
}
