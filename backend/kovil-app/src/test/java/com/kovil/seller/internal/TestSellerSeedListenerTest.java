package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerDtos.ApplicationView;
import com.kovil.user.api.TestSellerAccountSeeded;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TestSellerSeedListenerTest {

  private final SellerService sellers = mock(SellerService.class);
  private final SellerRepository repo = mock(SellerRepository.class);
  private final TestSellerSeedListener listener = new TestSellerSeedListener(sellers, repo);

  @Test
  void sampleDraftPassesTheRealApplicationRules() {
    assertThatCode(() -> SellerDraftValidator.validate(TestSellerSeedListener.DRAFT))
        .doesNotThrowAnyException();
  }

  @Test
  void appliesAndApprovesWithTheFirstAdminAsReviewer() {
    UUID applicationId = UUID.randomUUID();
    when(repo.profileExistsForUser(7L)).thenReturn(false);
    when(repo.findOpenByUser(7L)).thenReturn(Optional.empty());
    when(sellers.apply(7L, TestSellerSeedListener.DRAFT))
        .thenReturn(
            new ApplicationView(applicationId, "REQUESTED", null, Instant.EPOCH, null, List.of()));

    listener.onSeeded(new TestSellerAccountSeeded(7L, 3L));

    verify(sellers).approve(applicationId, 3L);
  }

  @Test
  void doesNothingOnceTheSellerExists() {
    when(repo.profileExistsForUser(7L)).thenReturn(true);

    listener.onSeeded(new TestSellerAccountSeeded(7L, 3L));

    verify(sellers, never()).apply(anyLong(), any());
    verify(sellers, never()).approve(any(), anyLong());
  }
}
