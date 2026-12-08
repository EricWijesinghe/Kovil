package com.kovil.solution.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SolutionKeysTest {

  @Test
  void generatedKeysAreUniqueAndPrefixed() {
    String first = SolutionKeys.generate();
    String second = SolutionKeys.generate();

    assertThat(first).startsWith(SolutionKeys.PREFIX).isNotEqualTo(second);
    assertThat(first.length()).isGreaterThan(40);
  }

  @Test
  void hashIsDeterministicHexAndNeverEqualsPlaintext() {
    String key = "kvl_example-key";

    String hash = SolutionKeys.hash(key);

    assertThat(hash).isEqualTo(SolutionKeys.hash(key)).hasSize(64).matches("[0-9a-f]{64}");
    assertThat(hash).doesNotContain(key);
    assertThat(SolutionKeys.hash("kvl_other-key")).isNotEqualTo(hash);
  }

  @Test
  void displayPrefixExposesOnlyTheHead() {
    String key = SolutionKeys.generate();

    String prefix = SolutionKeys.displayPrefix(key);

    assertThat(prefix).hasSize(SolutionKeys.PREFIX.length() + 4).isEqualTo(key.substring(0, 8));
  }
}
