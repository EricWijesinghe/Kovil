package com.kovil.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class CursorPageTest {

  @Test
  void lastPageHasNoCursor() {
    CursorPage<String> page = CursorPage.of(List.of("a", "b"), 2, s -> s);

    assertThat(page.items()).containsExactly("a", "b");
    assertThat(page.nextCursor()).isNull();
  }

  @Test
  void extraRowProducesCursorAtLastReturnedItem() {
    CursorPage<String> page = CursorPage.of(List.of("a", "b", "c"), 2, s -> s);

    assertThat(page.items()).containsExactly("a", "b");
    assertThat(CursorCodec.decode(page.nextCursor())).isEqualTo("b");
  }

  @Test
  void emptyResultHasNoCursor() {
    CursorPage<String> page = CursorPage.of(List.of(), 20, s -> s);

    assertThat(page.items()).isEmpty();
    assertThat(page.nextCursor()).isNull();
  }
}
