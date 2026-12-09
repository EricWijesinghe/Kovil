package com.kovil.seller.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerExposureBlockTest {

  private static final UUID PID = UUID.fromString("11111111-1111-1111-1111-111111111111");

  private SellerRepository repo;
  private AuditWriter audit;
  private SellerService service;

  @BeforeEach
  void setUp() {
    repo = mock(SellerRepository.class);
    audit = mock(AuditWriter.class);
    service =
        new SellerService(
            repo, mock(SellerCrypto.class), mock(ApplicationEventPublisher.class), audit);
    ProfileRow profile =
        new ProfileRow(
            7L,
            PID,
            "Shop",
            "SOLE",
            null,
            null,
            "NONE",
            "L0",
            "NONE",
            Instant.now(),
            new SealedIdentity(null, null, null, null, null));
    org.mockito.Mockito.when(repo.findProfileByPublicId(PID)).thenReturn(Optional.of(profile));
  }

  @Test
  void exposureBlockWritesPenaltyWithReasonAndAudits() {
    Actor actor = new Actor(42L, Set.of(Role.ADMIN));

    service.blockExposure(PID, actor, "repeated sold-out");

    verify(repo).insertExposureBlock(eq(7L), eq("repeated sold-out"), any(Instant.class));
    verify(audit)
        .append(
            org.mockito.ArgumentMatchers.argThat(
                (AuditEvent e) ->
                    e.action().equals(SellerService.EXPOSURE_BLOCK_ACTION)
                        && e.actorId() == 42L
                        && e.after().equals("repeated sold-out")));
  }
}
