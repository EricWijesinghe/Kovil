package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.community.internal.AdminCommunityService.PostAction;
import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class PostActionTest {

  @Test
  void hideOnlyAppliesToVisiblePosts() {
    assertThat(PostAction.HIDE.target("VISIBLE")).isEqualTo("HIDDEN");
    assertThatThrownBy(() -> PostAction.HIDE.target("HIDDEN")).isInstanceOf(ApiException.class);
  }

  @Test
  void restoreOnlyReturnsHiddenPostsToVisible() {
    assertThat(PostAction.RESTORE.target("HIDDEN")).isEqualTo("VISIBLE");
    assertThatThrownBy(() -> PostAction.RESTORE.target("DELETED")).isInstanceOf(ApiException.class);
  }

  @Test
  void deleteAppliesToVisibleOrHiddenButNotTwice() {
    assertThat(PostAction.DELETE.target("VISIBLE")).isEqualTo("DELETED");
    assertThat(PostAction.DELETE.target("HIDDEN")).isEqualTo("DELETED");
    assertThatThrownBy(() -> PostAction.DELETE.target("DELETED")).isInstanceOf(ApiException.class);
  }
}
