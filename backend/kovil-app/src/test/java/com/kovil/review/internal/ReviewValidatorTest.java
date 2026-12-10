package com.kovil.review.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.review.api.ReviewDtos.FitFeedback;
import com.kovil.review.api.ReviewDtos.ReviewRequest;
import com.kovil.shared.web.ApiException;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReviewValidatorTest {

  private static final long USER = 42L;

  @Test
  void bodyMetricsNeedOptIn() {
    ReviewRequest request = request(false, 170, null, List.of());

    assertThatThrownBy(() -> ReviewValidator.check(request, USER)).isInstanceOf(ApiException.class);
  }

  @Test
  void optedInMetricsPass() {
    ReviewRequest request = request(true, 170, 60, List.of());

    assertThatCode(() -> ReviewValidator.check(request, USER)).doesNotThrowAnyException();
  }

  @Test
  void photoMustSitUnderCallersOwnPrefix() {
    String foreign = "reviews/7/abcdefgh1234.jpg";

    assertThatThrownBy(() -> ReviewValidator.checkMedia(List.of(foreign), USER))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void ownPhotoPasses() {
    assertThatCode(() -> ReviewValidator.checkMedia(List.of("reviews/42/abcdefgh1234.webp"), USER))
        .doesNotThrowAnyException();
  }

  @Test
  void traversalInsidePrefixIsRejected() {
    String traversal = "reviews/42/../../other.jpg";

    assertThatThrownBy(() -> ReviewValidator.checkMedia(List.of(traversal), USER))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void moreThanFivePhotosIsRejected() {
    List<String> six =
        List.of(
            "reviews/42/aaaaaaaa1.jpg",
            "reviews/42/aaaaaaaa2.jpg",
            "reviews/42/aaaaaaaa3.jpg",
            "reviews/42/aaaaaaaa4.jpg",
            "reviews/42/aaaaaaaa5.jpg",
            "reviews/42/aaaaaaaa6.jpg");

    assertThatThrownBy(() -> ReviewValidator.checkMedia(six, USER))
        .isInstanceOf(ApiException.class);
  }

  private static ReviewRequest request(
      boolean optIn, Integer height, Integer weight, List<String> media) {
    return new ReviewRequest(
        5, FitFeedback.TRUE_TO_SIZE, height, weight, optIn, "t", "b", media, null);
  }
}
