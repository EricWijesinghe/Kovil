package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.recs.api.RecsDtos.RecoWeightsDto;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RecoWeightsServiceTest {

  private final RecoWeightsRepository repo = mock(RecoWeightsRepository.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final RecoWeightsService service = new RecoWeightsService(repo, audit);

  @Test
  void returnsSeededDefaultsWhenRowMissing() {
    when(repo.find()).thenReturn(Optional.empty());

    RecoWeightsDto current = service.current();

    assertThat(current.preference()).isEqualTo(0.4);
    assertThat(current.exploreEvery()).isEqualTo(5);
  }

  @Test
  void savesValidWeightsWithActor() {
    RecoWeightsDto next = new RecoWeightsDto(0.3, 0.3, 0.2, 0.2, 4, 14);

    RecoWeightsDto saved = service.update(new Actor(42L, Set.of(Role.ADMIN)), next);

    assertThat(saved).isEqualTo(next);
    verify(repo).save(any(), anyLong());
  }

  @Test
  void auditsEveryChangeWithBeforeAndAfter() {
    when(repo.find()).thenReturn(Optional.of(RecoWeights.DEFAULT));
    RecoWeightsDto next = new RecoWeightsDto(0.3, 0.3, 0.2, 0.2, 4, 14);

    service.update(new Actor(42L, Set.of(Role.ADMIN)), next);

    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo("reco_weights.updated");
    assertThat(event.getValue().actorId()).isEqualTo(42L);
    assertThat(event.getValue().before()).contains("\"exploreEvery\":5");
    assertThat(event.getValue().after()).contains("\"exploreEvery\":4");
  }

  @Test
  void rejectedWeightsAreNotAudited() {
    RecoWeightsDto bad = new RecoWeightsDto(0.9, 0.2, 0.2, 0.2, 5, 7);

    assertThatThrownBy(() -> service.update(new Actor(42L, Set.of(Role.ADMIN)), bad))
        .isInstanceOf(ApiException.class);
    verify(audit, never()).append(any());
  }

  @Test
  void rejectsInvalidWeightsWithoutWriting() {
    RecoWeightsDto bad = new RecoWeightsDto(0.9, 0.2, 0.2, 0.2, 5, 7);

    assertThatThrownBy(() -> service.update(new Actor(42L, Set.of(Role.ADMIN)), bad))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).save(any(), anyLong());
  }
}
