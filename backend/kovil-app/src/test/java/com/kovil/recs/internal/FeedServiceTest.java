package com.kovil.recs.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class FeedServiceTest {

  @Test
  void missingCursorStartsAtZero() {
    assertThat(FeedService.parseCursor(null)).isZero();
    assertThat(FeedService.parseCursor("  ")).isZero();
  }

  @Test
  void numericCursorIsOffset() {
    assertThat(FeedService.parseCursor("40")).isEqualTo(40);
  }

  @Test
  void malformedOrNegativeCursorIsRejected() {
    assertThatThrownBy(() -> FeedService.parseCursor("abc")).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> FeedService.parseCursor("-1")).isInstanceOf(ApiException.class);
  }
}
