package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.community.api.CommunityDtos.PostView;
import com.kovil.community.api.CommunityDtos.SeedPost;
import com.kovil.community.api.CommunityRewards;
import com.kovil.community.internal.CommunityRows.PostRow;
import com.kovil.media.api.MediaApi;
import com.kovil.review.api.ReviewPurchasePort;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorCodec;
import com.kovil.shared.web.CursorPage;
import com.kovil.translation.api.TranslationApi;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class CommunitySeedPostsTest {

  private final CommunityRepository repo = mock(CommunityRepository.class);
  private final RateLimiter rateLimiter = mock(RateLimiter.class);
  private final CommunityService service =
      new CommunityService(
          repo,
          mock(CommunityModerationRepository.class),
          rateLimiter,
          mock(TranslationApi.class),
          mock(ApplicationEventPublisher.class),
          mock(MediaApi.class),
          mock(CommunityRewards.class),
          mock(ReviewPurchasePort.class));

  @Test
  void operatorPostIsStoredAsKovilAuthorPinnedAndSkipsRateLimit() {
    when(repo.insertPost(
            anyLong(),
            anyString(),
            isNull(),
            isNull(),
            anyString(),
            isNull(),
            any(),
            eq("KOVIL"),
            eq(true)))
        .thenReturn(7L);

    service.createOperatorPost(1L, new SeedPost("OOTD", "Summer edit", "en", List.of(), true));

    verify(repo)
        .insertPost(
            eq(1L),
            eq("OOTD"),
            isNull(),
            eq("en"),
            eq("Summer edit"),
            isNull(),
            any(),
            eq("KOVIL"),
            eq(true));
    verify(rateLimiter, never()).consume(anyString(), any());
  }

  @Test
  void pinOnUnknownOrNonOperatorPostIsNotFound() {
    UUID id = UUID.randomUUID();
    when(repo.setPinned(id, true)).thenReturn(false);

    assertThatThrownBy(() -> service.setOperatorPinned(id, true)).isInstanceOf(ApiException.class);
  }

  @Test
  void firstPageLeadsWithPinnedPostsAndLaterPagesDoNot() {
    when(repo.listPinned(anyLong(), anyString(), isNull(), anyInt())).thenReturn(List.of(row(9L)));
    when(repo.listPosts(anyLong(), anyString(), isNull(), anyLong(), anyInt()))
        .thenReturn(List.of(row(5L)));

    CursorPage<PostView> first = service.listPosts(0L, "OOTD", null, null, null, 20);
    assertThat(first.items()).extracting(PostView::pinned).containsExactly(true, false);

    service.listPosts(0L, "OOTD", null, null, CursorCodec.encode("5"), 20);
    verify(repo, times(1)).listPinned(anyLong(), anyString(), any(), anyInt());
  }

  private static PostRow row(long id) {
    return new PostRow(
        id,
        UUID.randomUUID(),
        2L,
        "OOTD",
        null,
        null,
        "Kovil",
        null,
        false,
        "body",
        null,
        0L,
        0L,
        false,
        false,
        Instant.EPOCH,
        id == 9L);
  }
}
