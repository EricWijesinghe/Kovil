package com.kovil.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CursorCodecTest {

  @Test
  void roundTripsPosition() {
    String cursor = CursorCodec.encode("0190f0a2-7c11-7000-8000-000000000001");

    assertThat(CursorCodec.decode(cursor)).isEqualTo("0190f0a2-7c11-7000-8000-000000000001");
  }

  @Test
  void blankOrMissingCursorMeansFirstPage() {
    assertThat(CursorCodec.decode(null)).isNull();
    assertThat(CursorCodec.decode("  ")).isNull();
  }

  @Test
  void rejectsGarbageCursor() {
    assertThatThrownBy(() -> CursorCodec.decode("***not base64***"))
        .isInstanceOf(ApiException.class)
        .extracting(e -> ((ApiException) e).code())
        .isEqualTo(ErrorCode.VALIDATION_FAILED);
  }
}
