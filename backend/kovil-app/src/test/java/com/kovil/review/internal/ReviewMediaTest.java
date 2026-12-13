package com.kovil.review.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.media.api.MediaPurpose;
import com.kovil.media.api.MediaView;
import com.kovil.review.api.ReviewDtos.ReviewPhoto;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReviewMediaTest {

  private static final UUID READY = UUID.fromString("0190a000-0000-7000-8000-0000000000aa");
  private static final UUID GONE = UUID.fromString("0190a000-0000-7000-8000-0000000000bb");

  @Test
  void legacyKeysAndMediaIdsAreToldApart() {
    assertThat(ReviewMedia.isLegacyKey("reviews/7/abcdefgh.jpg")).isTrue();
    assertThat(ReviewMedia.mediaId(READY.toString())).contains(READY);
  }

  @Test
  void photosKeepOrderAndDropUnservedIds() {
    MediaView view = new MediaView(READY, MediaPurpose.REVIEW, "t", "m", "l");

    List<ReviewPhoto> photos =
        ReviewMedia.photos(
            List.of("reviews/7/abcdefgh.jpg", GONE.toString(), READY.toString()),
            Map.of(READY, view));

    assertThat(photos).containsExactly(new ReviewPhoto(READY, "t", "m", "l"));
  }
}
