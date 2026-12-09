package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.community.api.CommunityDtos.CreatedComment;
import com.kovil.community.api.CommunityDtos.CreatedPost;
import com.kovil.community.api.CommunityDtos.NewComment;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.api.CommunityDtos.PurchasedProduct;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.loyalty.api.LoyaltyApi;
import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.review.api.ReviewPurchasePort;
import com.kovil.review.api.ReviewPurchasePort.DeliveredProduct;
import com.kovil.shared.ratelimit.RateLimiter;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CommunityServiceTest {

  private static final long AUTHOR = 7L;
  private static final long OTHER = 8L;
  private static final long POST_ID = 3L;
  private static final UUID POST = UUID.randomUUID();
  private static final UUID PHOTO = UUID.randomUUID();
  private static final UUID BOUGHT = UUID.randomUUID();

  private final CommunityRepository repo = mock(CommunityRepository.class);
  private final MediaApi media = mock(MediaApi.class);
  private final LoyaltyApi loyalty = mock(LoyaltyApi.class);
  private final ReviewPurchasePort purchases = mock(ReviewPurchasePort.class);
  private final CommunityService service =
      new CommunityService(repo, mock(RateLimiter.class), media, loyalty, purchases);

  @Test
  void ootdWithoutPhotoIsRejectedBeforeAnyWrite() {
    NewPost request = new NewPost("OOTD", "Winter look", null, List.of());

    assertThatThrownBy(() -> service.createPost(AUTHOR, request)).hasMessageContaining("photo");
    verify(repo, never()).insertPost(anyLong(), any(), any(), any(), any());
  }

  @Test
  void photoMustBeAReadyUploadOfTheAuthorForCommunity() {
    NewPost request = new NewPost("OOTD", "Winter look", PHOTO, List.of());
    when(repo.insertPost(anyLong(), any(), any(), any(), any())).thenReturn(POST_ID);

    service.createPost(AUTHOR, request);

    verify(media).requireReadyOwned(AUTHOR, MediaPurpose.COMMUNITY, List.of(PHOTO));
  }

  @Test
  void ootdTagOfAVerifiedPurchaseEarnsTheLoyaltyReward() {
    UUID other = UUID.randomUUID();
    NewPost request = new NewPost("OOTD", "Winter look", PHOTO, List.of(BOUGHT, other));
    when(repo.insertPost(anyLong(), any(), any(), any(), any())).thenReturn(POST_ID);
    when(repo.liveProductIds(List.of(BOUGHT, other))).thenReturn(List.of(11L, 12L));
    when(loyalty.earnOotd(AUTHOR, List.of(BOUGHT, other))).thenReturn(1_000L);

    CreatedPost created = service.createPost(AUTHOR, request);

    assertThat(created.pointsEarned()).isEqualTo(1_000L);
  }

  @Test
  void ootdWithoutPurchasedTagEarnsNothing() {
    NewPost request = new NewPost("OOTD", "Thrifted", PHOTO, List.of());
    when(repo.insertPost(anyLong(), any(), any(), any(), any())).thenReturn(POST_ID);

    CreatedPost created = service.createPost(AUTHOR, request);

    assertThat(created.pointsEarned()).isZero();
    verify(loyalty, never()).earnOotd(anyLong(), any());
  }

  @Test
  void tagCandidatesAreTheMembersVerifiedPurchases() {
    Instant delivered = Instant.parse("2026-11-28T00:00:00Z");
    when(purchases.deliveredProducts(AUTHOR))
        .thenReturn(List.of(new DeliveredProduct(BOUGHT, "Wool coat", 79_920L, delivered)));

    assertThat(service.tagCandidates(AUTHOR))
        .containsExactly(new PurchasedProduct(BOUGHT, "Wool coat", 79_920L, delivered));
  }

  @Test
  void questionNeverEarnsOotdPoints() {
    NewPost request = new NewPost("QUESTION", "Size help?", null, List.of());
    when(repo.insertPost(anyLong(), any(), any(), any(), any())).thenReturn(POST_ID);

    assertThat(service.createPost(AUTHOR, request).pointsEarned()).isZero();
    verify(loyalty, never()).earnOotd(anyLong(), any());
  }

  @Test
  void commentOnAnotherMembersPostEarnsTheCommentReward() {
    when(repo.postRef(POST)).thenReturn(Optional.of(new PostRef(POST_ID, AUTHOR, "VISIBLE")));
    when(repo.insertComment(eq(POST_ID), eq(OTHER), any(), any())).thenReturn(21L);
    when(loyalty.earnComment(OTHER, 21L)).thenReturn(10L);

    CreatedComment created = service.addComment(OTHER, POST, new NewComment("Love it"));

    assertThat(created.pointsEarned()).isEqualTo(10L);
  }

  @Test
  void commentOnOwnPostEarnsNothing() {
    when(repo.postRef(POST)).thenReturn(Optional.of(new PostRef(POST_ID, AUTHOR, "VISIBLE")));
    when(repo.insertComment(eq(POST_ID), eq(AUTHOR), any(), any())).thenReturn(22L);

    CreatedComment created = service.addComment(AUTHOR, POST, new NewComment("Thanks all"));

    assertThat(created.pointsEarned()).isZero();
    verify(loyalty, never()).earnComment(anyLong(), anyLong());
  }
}
