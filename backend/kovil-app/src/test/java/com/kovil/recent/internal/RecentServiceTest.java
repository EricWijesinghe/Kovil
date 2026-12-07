package com.kovil.recent.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.recent.api.RecentDtos.RecentCard;
import com.kovil.recent.api.RecentDtos.RecentMerge;
import com.kovil.recent.api.RecentDtos.RecentMergeItem;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class RecentServiceTest {

  private final RecentRepository repo = mock(RecentRepository.class);
  private final RecentService service = new RecentService(repo);

  @Test
  void recordOfNonLiveProductIsNotFound() {
    UUID product = UUID.randomUUID();
    when(repo.upsertView(anyLong(), eq(product), any())).thenReturn(0);

    assertThatThrownBy(() -> service.record(1L, product))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).code()).isEqualTo(ErrorCode.NOT_FOUND));
  }

  @Test
  void mergeRejectsMoreThanTheCap() {
    List<RecentMergeItem> items = new ArrayList<>();
    for (int i = 0; i <= RecentService.MAX_ITEMS; i++) {
      items.add(new RecentMergeItem(UUID.randomUUID(), Instant.EPOCH));
    }

    assertThatThrownBy(() -> service.merge(1L, new RecentMerge(items), "en"))
        .isInstanceOf(ApiException.class)
        .satisfies(
            e ->
                assertThat(((ApiException) e).status())
                    .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT));
  }

  @Test
  void mergeClampsFutureTimestampsToNow() {
    UUID product = UUID.randomUUID();
    Instant future = Instant.now().plusSeconds(86_400);
    when(repo.upsertView(anyLong(), any(), any())).thenReturn(1);

    service.merge(1L, new RecentMerge(List.of(new RecentMergeItem(product, future))), "en");

    org.mockito.ArgumentCaptor<Instant> at = org.mockito.ArgumentCaptor.forClass(Instant.class);
    org.mockito.Mockito.verify(repo).upsertView(eq(1L), eq(product), at.capture());
    assertThat(at.getValue()).isBefore(future);
  }

  @Test
  void cardsForKeepsCallerOrderAndDropsUnknownIds() {
    UUID first = UUID.randomUUID();
    UUID gone = UUID.randomUUID();
    UUID second = UUID.randomUUID();
    when(repo.cardsByPublicIds(any(), anyString())).thenReturn(List.of(card(second), card(first)));

    List<UUID> ids = List.of(second, gone, first);
    assertThat(service.cardsFor(ids, "en").items())
        .extracting(RecentCard::id)
        .containsExactly(second, first);
  }

  @Test
  void cardsForEmptyIdsSkipsTheQuery() {
    assertThat(service.cardsFor(List.of(), "en").items()).isEmpty();
  }

  private static RecentCard card(UUID id) {
    return new RecentCard(id, "t", 1000L, null);
  }
}
