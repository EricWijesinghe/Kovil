package com.kovil.ai.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AiPropertiesTest {

  @Test
  void defaultsAreInRegionAndCrossRegionOff() {
    AiProperties p = new AiProperties(false, null, null, null, false, null);

    assertThat(p.region()).isEqualTo("ap-northeast-2");
    assertThat(p.embeddingModel()).isEqualTo("amazon.titan-embed-text-v2:0");
    assertThat(p.effectiveChatModel()).isEqualTo("anthropic.claude-opus-5-5");
  }

  @Test
  void crossRegionPrefixAppliesOnlyWhenAllowed() {
    AiProperties allowed = new AiProperties(true, null, null, null, true, "global");
    AiProperties denied = new AiProperties(true, null, null, null, false, "global");

    assertThat(allowed.effectiveChatModel()).isEqualTo("global.anthropic.claude-opus-5-5");
    assertThat(denied.effectiveChatModel()).isEqualTo("anthropic.claude-opus-5-5");
  }

  @Test
  void prefixedModelWithoutConsentFailsAtStartup() {
    assertThatThrownBy(
            () -> new AiProperties(true, null, null, "us.anthropic.claude-opus-5-5", false, null))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("allow-cross-region");
  }

  @Test
  void unknownPrefixFailsAtStartup() {
    assertThatThrownBy(() -> new AiProperties(true, null, null, null, true, "eu"))
        .isInstanceOf(IllegalStateException.class);
  }
}
