package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.recs.api.RecsDtos.RecoWeightsDto;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecoWeightsServiceTest {

  private final RecoWeightsRepository repo = mock(RecoWeightsRepository.class);
  private final RecoWeightsService service = new RecoWeightsService(repo);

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
  void rejectsInvalidWeightsWithoutWriting() {
    RecoWeightsDto bad = new RecoWeightsDto(0.9, 0.2, 0.2, 0.2, 5, 7);

    assertThatThrownBy(() -> service.update(new Actor(42L, Set.of(Role.ADMIN)), bad))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).save(any(), anyLong());
  }
}
