package com.kovil.recent.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RecentControllerTest {

  @Test
  void blankOrMissingIdsParseToEmpty() {
    assertThat(RecentIds.parse(null)).isEmpty();
    assertThat(RecentIds.parse(" , ")).isEmpty();
  }

  @Test
  void parsesDistinctUuidsInOrder() {
    UUID a = UUID.randomUUID();
    UUID b = UUID.randomUUID();
    assertThat(RecentIds.parse(a + "," + b + "," + a)).containsExactly(a, b);
  }

  @Test
  void rejectsNonUuid() {
    assertThatThrownBy(() -> RecentIds.parse("not-a-uuid")).isInstanceOf(ApiException.class);
  }

  @Test
  void rejectsMoreThanTheGuestCap() {
    List<String> many = new ArrayList<>();
    for (int i = 0; i <= RecentIds.MAX_GUEST_IDS; i++) {
      many.add(UUID.randomUUID().toString());
    }
    assertThatThrownBy(() -> RecentIds.parse(String.join(",", many)))
        .isInstanceOf(ApiException.class);
  }
}
