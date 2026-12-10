package com.kovil.review.internal;

import static org.mockito.Mockito.verify;

import com.kovil.review.api.ReviewEvents;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReviewRewardListenerTest {

  @Mock private ReviewRepository reviews;

  @Test
  void marksTheReviewAsPointRewarded() {
    UUID order = UUID.randomUUID();
    new ReviewRewardListener(reviews)
        .onReviewRewarded(new ReviewEvents.ReviewRewarded(7L, order, 9L));

    verify(reviews).markPointsRewarded(7L, order, 9L);
  }
}
