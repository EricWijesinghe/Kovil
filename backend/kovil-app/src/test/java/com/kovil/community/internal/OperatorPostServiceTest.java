package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityAdminDtos.OperatorPostRequest;
import com.kovil.community.api.CommunityApi;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OperatorPostServiceTest {

  private static final Actor STAFF = new Actor(1L, Set.of(Role.STAFF));
  private static final UUID OPERATOR = UUID.fromString("0190a000-0000-7000-8000-000000000001");
  private static final UUID POST = UUID.fromString("0190a000-0000-7000-8000-000000000002");
  private static final UUID PRODUCT = UUID.fromString("0190a000-0000-7000-8000-000000000003");

  private final CommunityApi community = mock(CommunityApi.class);
  private final CommunityRepository posts = mock(CommunityRepository.class);
  private final OperatorPostRepository operator = mock(OperatorPostRepository.class);
  private final UserAccounts accounts = mock(UserAccounts.class);
  private final AuditWriter audit = mock(AuditWriter.class);

  private OperatorPostService service(String operatorAccount) {
    return new OperatorPostService(community, posts, operator, accounts, audit, operatorAccount);
  }

  @Test
  void createPostsAsOperatorAndPinsWhenAsked() {
    when(accounts.require(OPERATOR))
        .thenReturn(new UserAccount(9L, OPERATOR, "Kovil", "ko", null, null));
    when(community.createPost(anyLong(), any(NewPost.class))).thenReturn(POST);
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));
    OperatorPostRequest request =
        new OperatorPostRequest("OOTD", "How to layer for -10C", List.of(PRODUCT), true);

    UUID created = service(OPERATOR.toString()).create(STAFF, request);

    assertThat(created).isEqualTo(POST);
    verify(community)
        .createPost(
            9L, new NewPost("OOTD", null, "How to layer for -10C", null, List.of(PRODUCT), "en"));
    verify(operator).markOperator(5L, true);
    verify(audit).append(any(AuditEvent.class));
  }

  @Test
  void createFailsWhenOperatorAccountIsNotConfigured() {
    OperatorPostRequest request = new OperatorPostRequest("QUESTION", "Hi", null, false);

    assertThatThrownBy(() -> service("").create(STAFF, request))
        .isInstanceOf(ApiException.class)
        .hasMessage("Operator account is not configured");
    verify(community, never()).createPost(anyLong(), any());
  }

  @Test
  void unpinRejectsPostsThatAreNotOperatorPosts() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));
    when(operator.setPinned(eq(5L), eq(false))).thenReturn(0);

    assertThatThrownBy(() -> service(OPERATOR.toString()).setPinned(STAFF, POST, false))
        .isInstanceOf(ApiException.class)
        .hasMessage("Operator post not found");
  }

  @Test
  void pinWritesAuditRow() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));
    when(operator.setPinned(5L, true)).thenReturn(1);

    service(OPERATOR.toString()).setPinned(STAFF, POST, true);

    verify(audit).append(any(AuditEvent.class));
  }
}
