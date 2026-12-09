package com.kovil.community.internal;

import static com.kovil.community.api.CommunityDtos.KIND_OOTD;
import static com.kovil.community.api.CommunityDtos.KIND_QUESTION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CommunityQuestionTopicTest {

  @Test
  void questionKeepsAllowedTopicAndDefaultsMissingToOther() {
    assertThat(CommunityService.topicOf(KIND_QUESTION, "SKIN_TYPE")).isEqualTo("SKIN_TYPE");
    assertThat(CommunityService.topicOf(KIND_QUESTION, null)).isEqualTo("OTHER");
  }

  @Test
  void rejectsUnknownQuestionTopic() {
    assertThatThrownBy(() -> CommunityService.topicOf(KIND_QUESTION, "PRICE"))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void ootdPostNeverStoresTopic() {
    assertThat(CommunityService.topicOf(KIND_OOTD, "SIZE")).isNull();
  }
}
