package com.kovil.trust.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.security.Actor;
import com.kovil.trust.api.SanctionKind;
import com.kovil.trust.api.TrustDtos.SanctionRequest;
import com.kovil.trust.api.TrustDtos.SanctionView;
import com.kovil.trust.api.TrustDtos.SubjectType;
import com.kovil.trust.internal.TrustSanctionRepository.SanctionRow;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class TrustSanctionServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final long SELLER_ID = 42L;
  private static final long STAFF_ID = 7L;

  private TrustSanctionRepository sanctions;
  private TrustAudit audit;
  private TrustSanctionService service;
  private final Actor staff = new Actor(STAFF_ID, Set.of());

  @BeforeEach
  void setUp() {
    sanctions = mock(TrustSanctionRepository.class);
    TrustSubjects subjects = mock(TrustSubjects.class);
    audit = mock(TrustAudit.class);
    ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    service = new TrustSanctionService(sanctions, subjects, audit, events, clock);
    when(subjects.userId(any())).thenReturn(Optional.of(SELLER_ID));
  }

  @Test
  void exposureBlockIsFixedToFourteenDaysAndAudited() {
    UUID target = UUID.randomUUID();
    when(sanctions.lock(any())).thenReturn(Optional.of(activeRow(target)));
    SanctionRequest request =
        new SanctionRequest(
            SubjectType.USER, target, SanctionKind.EXPOSURE_BLOCK, "sold-out pattern", null);

    SanctionView view = service.issueDirect(staff, request);

    ArgumentCaptor<NewSanction> sanction = ArgumentCaptor.forClass(NewSanction.class);
    verify(sanctions).insert(any(), sanction.capture(), eq(STAFF_ID), eq(NOW));
    assertThat(sanction.getValue().expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(14)));
    assertThat(sanction.getValue().kind()).isEqualTo(SanctionKind.EXPOSURE_BLOCK);
    assertThat(view.kind()).isEqualTo(SanctionKind.EXPOSURE_BLOCK);
    verify(audit)
        .record(
            eq(staff),
            eq("TRUST_SANCTION_ISSUED"),
            eq("trust_sanction"),
            any(),
            eq(TrustSanctionService.ACTIVE));
  }

  @Test
  void reportDecisionCannotChooseExposureBlockExpiry() {
    UUID target = UUID.randomUUID();
    when(sanctions.lock(any())).thenReturn(Optional.of(activeRow(target)));
    NewSanction fromReport =
        new NewSanction(
            SubjectType.USER,
            SELLER_ID,
            null,
            SanctionKind.EXPOSURE_BLOCK,
            "report",
            UUID.randomUUID(),
            null,
            null);

    service.issue(staff, fromReport);

    ArgumentCaptor<NewSanction> sanction = ArgumentCaptor.forClass(NewSanction.class);
    verify(sanctions).insert(any(), sanction.capture(), eq(STAFF_ID), eq(NOW));
    assertThat(sanction.getValue().expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(14)));
  }

  private static SanctionRow activeRow(UUID target) {
    return new SanctionRow(
        UUID.randomUUID(),
        SubjectType.USER,
        SELLER_ID,
        null,
        target,
        SanctionKind.EXPOSURE_BLOCK,
        TrustSanctionService.ACTIVE,
        NOW,
        NOW.plus(Duration.ofDays(14)),
        null);
  }
}
