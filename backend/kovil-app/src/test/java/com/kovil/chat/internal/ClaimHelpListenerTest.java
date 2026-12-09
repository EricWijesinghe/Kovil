package com.kovil.chat.internal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.kovil.returns.api.ReturnHelpRequested;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** A help request on a rejected claim escalates the buyer-seller chat thread once. */
class ClaimHelpListenerTest {

  @Test
  void helpRequestEscalatesBuyerSellerThread() {
    ReplyDeadlineService service = mock(ReplyDeadlineService.class);
    Instant at = Instant.parse("2026-12-07T01:00:00Z");

    new ClaimHelpListener(service)
        .onHelpRequested(new ReturnHelpRequested(UUID.randomUUID(), 1L, 3L, at));

    verify(service).escalateClaimHelp(1L, 3L, at);
  }
}
