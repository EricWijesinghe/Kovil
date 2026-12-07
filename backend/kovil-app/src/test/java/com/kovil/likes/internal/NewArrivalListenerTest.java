package com.kovil.likes.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.ProductApproved;
import com.kovil.likes.internal.FollowRepository.ArrivalInfo;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.shared.id.Ids;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NewArrivalListenerTest {

  private static final UUID PRODUCT = Ids.newUuidV7();
  private static final long SELLER = 2L;

  private final FollowRepository repo = mock(FollowRepository.class);
  private final NotifyApi notify = mock(NotifyApi.class);
  private final NewArrivalListener listener = new NewArrivalListener(repo, notify);

  @Test
  void alertsEveryFollowerAsMarketing() {
    when(repo.arrivalInfo(PRODUCT)).thenReturn(Optional.of(new ArrivalInfo("Linen shirt", "Shop")));
    when(repo.followersOf(SELLER)).thenReturn(List.of(10L, 11L));

    listener.onApproved(new ProductApproved(PRODUCT, SELLER));

    verify(notify)
        .enqueue(
            10L,
            NotifyCategory.MARKETING,
            TemplateKey.MARKETING_NOTICE,
            Map.of("headline", "Shop", "body", "Linen shirt"));
    verify(notify)
        .enqueue(
            11L,
            NotifyCategory.MARKETING,
            TemplateKey.MARKETING_NOTICE,
            Map.of("headline", "Shop", "body", "Linen shirt"));
  }

  @Test
  void missingProductSendsNothing() {
    when(repo.arrivalInfo(PRODUCT)).thenReturn(Optional.empty());

    listener.onApproved(new ProductApproved(PRODUCT, SELLER));

    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
  }
}
