package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.simple.JdbcClient;

class CollectionHoldServiceTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2027-01-05T01:00:00Z"), ZoneOffset.UTC);
  private static final Actor ADMIN = new Actor(9L, Set.of(Role.ADMIN));

  private final JdbcClient jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final CollectionHoldService service = new CollectionHoldService(jdbc, audit, CLOCK);

  @Test
  void blankOrOverlongNoteIsRejectedBeforeAnyWrite() {
    UUID id = UUID.randomUUID();

    assertThatThrownBy(() -> service.release(ADMIN, id, "  ")).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> service.release(ADMIN, id, null)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> service.release(ADMIN, id, "x".repeat(501)))
        .isInstanceOf(ApiException.class);
    verifyNoInteractions(jdbc, audit);
  }

  @Test
  void orderThatIsNotHeldIsNotFoundAndNotAudited() {
    when(jdbc.sql(anyString())
            .param(anyString(), any())
            .param(anyString(), any())
            .param(anyString(), any())
            .param(anyString(), any())
            .update())
        .thenReturn(0);

    assertThatThrownBy(() -> service.release(ADMIN, UUID.randomUUID(), "seller sent a receipt"))
        .isInstanceOf(ApiException.class);
    verify(audit, never()).append(any());
  }

  @Test
  void releaseIsAuditedAgainstTheSellerOrder() {
    UUID id = UUID.randomUUID();
    when(jdbc.sql(anyString())
            .param(anyString(), any())
            .param(anyString(), any())
            .param(anyString(), any())
            .param(anyString(), any())
            .update())
        .thenReturn(1);

    service.release(ADMIN, id, "seller sent the courier receipt");

    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    org.assertj.core.api.Assertions.assertThat(event.getValue().action())
        .isEqualTo("order.collection_hold.released");
    org.assertj.core.api.Assertions.assertThat(event.getValue().targetId())
        .isEqualTo(id.toString());
    org.assertj.core.api.Assertions.assertThat(event.getValue().actorId()).isEqualTo(9L);
  }
}
