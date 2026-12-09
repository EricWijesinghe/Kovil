package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class InboxServiceDealFieldsTest {

  @Test
  void keepsOnlyHttpsPhotos() {
    assertThat(InboxService.https("https://img.example.com/a.jpg"))
        .isEqualTo("https://img.example.com/a.jpg");
    assertThat(InboxService.https("http://img.example.com/a.jpg")).isNull();
    assertThat(InboxService.https("")).isNull();
    assertThat(InboxService.https(null)).isNull();
  }

  @Test
  void parsesDiscountOnlyInsideOneToNinetyNine() {
    assertThat(InboxService.discount("41")).isEqualTo(41);
    assertThat(InboxService.discount("0")).isNull();
    assertThat(InboxService.discount("100")).isNull();
    assertThat(InboxService.discount("abc")).isNull();
    assertThat(InboxService.discount(null)).isNull();
  }
}
