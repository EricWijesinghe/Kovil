package com.kovil.ads;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AbAssignerTest {

  private static final List<String> ARMS = List.of("A", "B");

  @Test
  void sameInputAlwaysSameArm() {
    String anon = UUID.randomUUID().toString();
    String first = AbAssigner.assign("exp-1", anon, ARMS);
    for (int i = 0; i < 20; i++) {
      assertThat(AbAssigner.assign("exp-1", anon, ARMS)).isEqualTo(first);
    }
  }

  @Test
  void splitIsRoughlyEvenAcrossPopulation() {
    int a = 0;
    for (int i = 0; i < 2000; i++) {
      if ("A".equals(AbAssigner.assign("exp-1", "anon-" + i, ARMS))) {
        a++;
      }
    }
    assertThat(a).isBetween(900, 1100);
  }

  @Test
  void experimentKeyChangesAssignmentForSameUser() {
    int differing = 0;
    for (int i = 0; i < 200; i++) {
      String anon = "anon-" + i;
      if (!AbAssigner.assign("exp-1", anon, ARMS).equals(AbAssigner.assign("exp-2", anon, ARMS))) {
        differing++;
      }
    }
    assertThat(differing).isBetween(50, 150);
  }

  @Test
  void rejectsEmptyVariantList() {
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> AbAssigner.assign("e", "a", List.of()))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
