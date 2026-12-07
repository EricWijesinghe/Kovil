package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.InboxPost;
import org.junit.jupiter.api.Test;

class InboxPostTest {

  @Test
  void acceptsInAppPath() {
    assertThatCode(() -> new InboxPost(1L, InboxKind.ORDER, "t", "b", "/orders/1"))
        .doesNotThrowAnyException();
  }

  @Test
  void rejectsBlankTitle() {
    assertThatThrownBy(() -> new InboxPost(1L, InboxKind.ORDER, " ", null, null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsExternalOrProtocolRelativeLinks() {
    assertThatThrownBy(() -> new InboxPost(1L, InboxKind.DEAL, "t", null, "https://evil.test"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new InboxPost(1L, InboxKind.DEAL, "t", null, "//evil.test"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
