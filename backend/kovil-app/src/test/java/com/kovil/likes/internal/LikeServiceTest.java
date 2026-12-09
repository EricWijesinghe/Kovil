package com.kovil.likes.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.likes.api.LikesDtos.LikedProduct;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class LikeServiceTest {

  private static final UUID PRODUCT = Ids.newUuidV7();
  private static final long BUYER = 1L;
  private static final long PRODUCT_ROW = 7L;

  private final LikeRepository repo = mock(LikeRepository.class);
  private final RateLimiter limiter = mock(RateLimiter.class);
  private final LikeService service = new LikeService(repo, limiter);

  @Test
  void firstLikeBumpsCounterUp() {
    when(repo.liveProductId(PRODUCT)).thenReturn(Optional.of(PRODUCT_ROW));
    when(repo.insertLike(BUYER, PRODUCT_ROW)).thenReturn(true);

    service.like(BUYER, PRODUCT);

    verify(repo).bumpLikeCount(PRODUCT_ROW, 1);
  }

  @Test
  void repeatLikeLeavesCounterAlone() {
    when(repo.liveProductId(PRODUCT)).thenReturn(Optional.of(PRODUCT_ROW));
    when(repo.insertLike(BUYER, PRODUCT_ROW)).thenReturn(false);

    service.like(BUYER, PRODUCT);

    verify(repo, never()).bumpLikeCount(anyLong(), anyInt());
  }

  @Test
  void likingProductThatIsNotLiveIsNotFound() {
    when(repo.liveProductId(PRODUCT)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.like(BUYER, PRODUCT))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.NOT_FOUND));
    verify(repo, never()).insertLike(anyLong(), anyLong());
  }

  @Test
  void unlikeBumpsCounterDownOnlyWhenRowRemoved() {
    when(repo.productId(PRODUCT)).thenReturn(Optional.of(PRODUCT_ROW));
    when(repo.deleteLike(BUYER, PRODUCT_ROW)).thenReturn(false);

    service.unlike(BUYER, PRODUCT);

    verify(repo, never()).bumpLikeCount(anyLong(), anyInt());
  }

  @Test
  void unlikeRemovingRowBumpsCounterDown() {
    when(repo.productId(PRODUCT)).thenReturn(Optional.of(PRODUCT_ROW));
    when(repo.deleteLike(BUYER, PRODUCT_ROW)).thenReturn(true);

    service.unlike(BUYER, PRODUCT);

    verify(repo).bumpLikeCount(PRODUCT_ROW, -1);
  }

  @Test
  void listCarriesThumbnailAndSoldOutFlag() {
    LikedRow row =
        new LikedRow(
            9L,
            PRODUCT,
            "Half coat",
            40_000L,
            "LIVE",
            3L,
            Instant.parse("2026-12-01T00:00:00Z"),
            50_000L,
            "https://img.example.com/coat.jpg",
            true);
    when(repo.listLiked(anyLong(), anyLong(), anyInt())).thenReturn(List.of(row));

    LikedProduct item = service.list(BUYER, null, null).items().get(0);

    assertThat(item.thumbnailUrl()).isEqualTo("https://img.example.com/coat.jpg");
    assertThat(item.soldOut()).isTrue();
    assertThat(item.compareAtKrw()).isEqualTo(50_000L);
  }

  @Test
  void countIsTheWishlistSizeForProfile() {
    when(repo.countLiked(BUYER)).thenReturn(4L);

    assertThat(service.count(BUYER).count()).isEqualTo(4L);
  }

  @Test
  void writesConsumeRateLimitForTheBuyer() {
    when(repo.liveProductId(PRODUCT)).thenReturn(Optional.of(PRODUCT_ROW));

    service.like(BUYER, PRODUCT);

    verify(limiter).consume("1", LikeService.WRITE_RULE);
  }
}
