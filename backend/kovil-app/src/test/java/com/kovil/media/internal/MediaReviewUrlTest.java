package com.kovil.media.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaApi.ReviewUrl;
import com.kovil.media.api.MediaPurpose;
import com.kovil.media.api.OpenSellerApplicationQuery;
import com.kovil.media.internal.MediaRepository.MediaRow;
import com.kovil.shared.ratelimit.RateLimiter;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MediaReviewUrlTest {

  private static final Instant NOW = Instant.parse("2026-12-10T03:00:00Z");
  private static final UUID ID = UUID.fromString("0196a000-0000-7000-8000-00000000bb01");

  private MediaRepository repo;
  private ObjectStorage storage;
  private MediaService service;

  @BeforeEach
  void setUp() {
    repo = mock(MediaRepository.class);
    storage = mock(ObjectStorage.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    MediaProperties props =
        new MediaProperties(
            "s3",
            "bucket",
            "ap-northeast-2",
            null,
            "",
            Duration.ofMinutes(15),
            Duration.ofMinutes(5));
    service =
        new MediaService(
            repo,
            storage,
            props,
            mock(RateLimiter.class),
            clock,
            new MediaViews(storage, props, clock),
            mock(OpenSellerApplicationQuery.class));
  }

  @Test
  void readyPrivateDocumentGetsNoStoreUrlCappedAtFiveMinutes() {
    when(repo.findByIds(List.of(ID))).thenReturn(List.of(row(MediaPurpose.SELLER_DOC, "READY")));
    when(storage.presignGetNoStore(anyString(), eq(MediaApi.REVIEW_URL_TTL)))
        .thenReturn("https://s3.example/signed");

    Optional<ReviewUrl> link = service.signedReviewUrl(7L, MediaPurpose.SELLER_DOC, ID);

    assertThat(link).isPresent();
    assertThat(link.get().url()).isEqualTo("https://s3.example/signed");
    assertThat(link.get().expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(5)));
    assertThat(link.get().moderationStatus()).isEqualTo("APPROVED");
    verify(storage).presignGetNoStore(any(), eq(Duration.ofMinutes(5)));
  }

  @Test
  void notReadyOrOtherPurposeIssuesNothing() {
    when(repo.findByIds(List.of(ID))).thenReturn(List.of(row(MediaPurpose.SELLER_DOC, "UPLOADED")));
    assertThat(service.signedReviewUrl(7L, MediaPurpose.SELLER_DOC, ID)).isEmpty();

    when(repo.findByIds(List.of(ID))).thenReturn(List.of(row(MediaPurpose.PRODUCT, "READY")));
    assertThat(service.signedReviewUrl(7L, MediaPurpose.SELLER_DOC, ID)).isEmpty();
  }

  @Test
  void documentOwnedByAnotherUserIsNotIssued() {
    when(repo.findByIds(List.of(ID))).thenReturn(List.of(row(MediaPurpose.SELLER_DOC, "READY")));

    assertThat(service.signedReviewUrl(99L, MediaPurpose.SELLER_DOC, ID)).isEmpty();
    verify(storage, org.mockito.Mockito.never()).presignGetNoStore(any(), any());
  }

  private static MediaRow row(MediaPurpose purpose, String status) {
    return new MediaRow(ID, 7L, purpose, "image/jpeg", 1000, status, "APPROVED", 800, 600);
  }
}
