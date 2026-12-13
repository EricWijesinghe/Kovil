package com.kovil.seller.internal;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** Staff decisions on seller applications are written to the audit log (spec-en-2). */
class SellerReviewAuditTest {

  private static final UUID APP_ID = UUID.fromString("018f0000-0000-7000-8000-000000000002");
  private static final long REVIEWER = 9L;

  @Test
  void rejectIsAuditedWithReviewerAndApplication() {
    SellerRepository repo = mock(SellerRepository.class);
    AuditWriter audit = mock(AuditWriter.class);
    Instant now = Instant.parse("2026-12-08T00:00:00Z");
    when(repo.lockByPublicId(APP_ID))
        .thenReturn(
            Optional.of(
                new ApplicationRow(
                    1L,
                    APP_ID,
                    SellerApplicationStatus.REQUESTED,
                    null,
                    now,
                    now,
                    mock(SellerFields.class))));
    SellerService service =
        new SellerService(
            repo,
            mock(SellerCrypto.class),
            mock(ApplicationEventPublisher.class),
            mock(StoreSettingsRepository.class),
            audit);

    service.reject(APP_ID, REVIEWER, "missing documents");

    verify(audit)
        .append(
            argThat(
                e ->
                    e.actorId() == REVIEWER
                        && "SELLER_APPLICATION_REJECTED".equals(e.action())
                        && "seller_application".equals(e.targetType())
                        && APP_ID.toString().equals(e.targetId())));
  }
}
