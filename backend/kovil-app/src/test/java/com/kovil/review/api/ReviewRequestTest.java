package com.kovil.review.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.review.api.ReviewDtos.FitFeedback;
import com.kovil.review.api.ReviewDtos.ReviewRequest;
import org.junit.jupiter.api.Test;

class ReviewRequestTest {

  @Test
  void keepsUsualSizeOnlyWithBodyOptIn() {
    ReviewRequest optedIn =
        new ReviewRequest(5, FitFeedback.SMALL, null, null, true, "t", "b", null, " M ");
    ReviewRequest notOptedIn =
        new ReviewRequest(5, FitFeedback.SMALL, null, null, false, "t", "b", null, "M");

    assertThat(optedIn.usualSize()).isEqualTo("M");
    assertThat(notOptedIn.usualSize()).isNull();
  }

  @Test
  void blankUsualSizeBecomesNull() {
    ReviewRequest blank = new ReviewRequest(5, null, null, null, true, null, null, null, "  ");

    assertThat(blank.usualSize()).isNull();
  }
}
