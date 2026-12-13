package com.kovil.privacy.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AcceptanceServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private final LegalDocumentRepository documents = mock(LegalDocumentRepository.class);
  private final AcceptanceRepository acceptances = mock(AcceptanceRepository.class);
  private final AcceptanceService service =
      new AcceptanceService(documents, acceptances, Clock.fixed(NOW, ZoneOffset.UTC));
  private final UUID terms = UUID.randomUUID();
  private final UUID privacy = UUID.randomUUID();
  private final UUID marketing = UUID.randomUUID();

  @Test
  void rejectsWhenRequiredDocumentMissing() {
    when(documents.current(NOW, PolicyService.CUSTOMER_KINDS)).thenReturn(current());

    assertThatThrownBy(() -> service.accept(7L, List.of(terms), AcceptanceService.SIGNUP))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("Required");
    verify(acceptances, never()).insert(anyLong(), any(), any(), any());
  }

  @Test
  void rejectsSupersededVersion() {
    when(documents.current(NOW, PolicyService.CUSTOMER_KINDS)).thenReturn(current());

    assertThatThrownBy(
            () -> service.accept(7L, List.of(terms, privacy, UUID.randomUUID()), "SIGNUP"))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("not current");
  }

  @Test
  void recordsEachAcceptedVersionWhenRequiredPresent() {
    when(documents.current(NOW, PolicyService.CUSTOMER_KINDS)).thenReturn(current());

    service.accept(7L, List.of(terms, privacy), AcceptanceService.SETTINGS);

    verify(acceptances).insert(eq(7L), eq(terms), eq("SETTINGS"), eq(NOW));
    verify(acceptances).insert(eq(7L), eq(privacy), eq("SETTINGS"), eq(NOW));
  }

  private List<LegalDocument> current() {
    return List.of(
        doc(terms, "TERMS", true),
        doc(privacy, "PRIVACY_POLICY", true),
        doc(marketing, "MARKETING", false));
  }

  private static LegalDocument doc(UUID id, String kind, boolean required) {
    return new LegalDocument(id, kind, "1.0.0", "t", "b", required, NOW);
  }
}
