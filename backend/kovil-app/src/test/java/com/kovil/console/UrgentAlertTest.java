package com.kovil.console;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class UrgentAlertTest {

  @Test
  void nothingNewIsNoAlert() {
    assertThat(new UrgentAlert(0, 0, 0).nonEmpty()).isEmpty();
  }

  @Test
  void bodyListsOnlyWhatArrivedAndTapOpensTheMostPressingQueue() {
    UrgentAlert both = new UrgentAlert(2, 0, 3);
    assertThat(both.body()).contains("응답 지연 채팅 2").contains("신고 게시물 3").doesNotContain("클레임");
    assertThat(both.data()).isEqualTo(Map.of("route", "/chats"));
    assertThat(new UrgentAlert(0, 1, 5).data()).isEqualTo(Map.of("route", "/claims"));
    assertThat(new UrgentAlert(0, 0, 1).data()).isEqualTo(Map.of("route", "/reports"));
  }
}
