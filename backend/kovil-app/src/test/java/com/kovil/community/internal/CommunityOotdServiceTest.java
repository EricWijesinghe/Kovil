package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.community.api.CommunityRewards;
import com.kovil.media.api.MediaApi;
import com.kovil.review.api.ReviewPurchasePort;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.CursorPage;
import com.kovil.translation.api.TranslationApi;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class CommunityOotdServiceTest {

  private static final UUID PRODUCT = UUID.randomUUID();

  private final CommunityRepository repo = mock(CommunityRepository.class);
  private final CommunityService service =
      new CommunityService(
          repo,
          mock(CommunityModerationRepository.class),
          mock(RateLimiter.class),
          mock(TranslationApi.class),
          mock(ApplicationEventPublisher.class),
          mock(MediaApi.class),
          mock(CommunityRewards.class),
          mock(ReviewPurchasePort.class));

  @Test
  void pageReturnsLimitItemsAndCursorWhenOneMoreExists() {
    when(repo.listOotdForProduct(eq(0L), eq(PRODUCT), eq(Long.MAX_VALUE), eq(2)))
        .thenReturn(List.of(post(9), post(8)));

    CursorPage<?> page = service.listOotdForProduct(0L, PRODUCT, "en", null, 1);

    assertThat(page.items()).hasSize(1);
    assertThat(page.nextCursor()).isNotNull();
  }

  @Test
  void lastPageHasNoCursor() {
    when(repo.listOotdForProduct(eq(0L), eq(PRODUCT), eq(Long.MAX_VALUE), eq(21)))
        .thenReturn(List.of(post(3)));

    CursorPage<?> page = service.listOotdForProduct(0L, PRODUCT, "en", null, null);

    assertThat(page.items()).hasSize(1);
    assertThat(page.nextCursor()).isNull();
  }

  private static CommunityRows.PostRow post(long id) {
    return new CommunityRows.PostRow(
        id,
        UUID.randomUUID(),
        1L,
        "OOTD",
        null,
        null,
        "Ann",
        null,
        false,
        "look",
        null,
        0L,
        0L,
        false,
        false,
        Instant.parse("2026-12-09T00:00:00Z"),
        false);
  }
}
