package com.kovil.community.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.community.api.CommunityAdminDtos.OperatorPostRequest;
import com.kovil.community.api.CommunityApi;
import com.kovil.community.api.CommunityDtos.CreatedPost;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.internal.CommunityRows.PostRef;
import com.kovil.media.api.MediaApi;
import com.kovil.media.api.MediaPurpose;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class OperatorPostServiceTest {

  private static final Actor STAFF = new Actor(1L, Set.of(Role.STAFF));
  private static final UUID OPERATOR_ACCOUNT =
      com.kovil.user.api.SystemAccounts.KOVIL_OPERATOR_PUBLIC_ID;
  private static final UUID POST = UUID.fromString("0190a000-0000-7000-8000-000000000002");
  private static final UUID PRODUCT = UUID.fromString("0190a000-0000-7000-8000-000000000003");

  private final CommunityApi community = mock(CommunityApi.class);
  private final CommunityRepository posts = mock(CommunityRepository.class);
  private final OperatorPostRepository operator = mock(OperatorPostRepository.class);
  private final UserAccounts accounts = mock(UserAccounts.class);
  private final AuditWriter audit = mock(AuditWriter.class);

  private final MediaApi media = mock(MediaApi.class);

  private OperatorPostService service() {
    return new OperatorPostService(community, posts, operator, accounts, audit, media);
  }

  @Test
  void createPostsAsOperatorAndPinsWhenAsked() {
    when(accounts.require(OPERATOR_ACCOUNT))
        .thenReturn(new UserAccount(9L, OPERATOR_ACCOUNT, "KOVIL", "ko", null, null));
    when(community.createOperatorPost(anyLong(), any(NewPost.class)))
        .thenReturn(new CreatedPost(POST, 0L));
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));
    OperatorPostRequest request =
        new OperatorPostRequest("OOTD", "How to layer for -10C", List.of(PRODUCT), null, true);

    UUID created = service().create(STAFF, request);

    assertThat(created).isEqualTo(POST);
    verify(community)
        .createOperatorPost(
            9L, new NewPost("OOTD", null, "How to layer for -10C", null, List.of(PRODUCT), "en"));
    verify(operator).markOperator(5L, true);
    verify(audit).append(any(AuditEvent.class));
  }

  @Test
  void createPublishesTheStaffMembersOwnReadyPhoto() {
    UUID photo = UUID.fromString("0190a000-0000-7000-8000-000000000004");
    when(accounts.require(OPERATOR_ACCOUNT))
        .thenReturn(new UserAccount(9L, OPERATOR_ACCOUNT, "KOVIL", "ko", null, null));
    when(community.createOperatorPost(anyLong(), any(NewPost.class)))
        .thenReturn(new CreatedPost(POST, 0L));
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));

    service().create(STAFF, new OperatorPostRequest("OOTD", "Layers", null, photo, false));

    verify(media).requireReadyOwned(1L, MediaPurpose.COMMUNITY, List.of(photo));
    verify(community)
        .createOperatorPost(9L, new NewPost("OOTD", null, "Layers", photo, List.of(), "en"));
  }

  @Test
  void createRefusesAPhotoUploadedByAnotherStaffMember() {
    UUID photo = UUID.fromString("0190a000-0000-7000-8000-000000000004");
    when(accounts.require(OPERATOR_ACCOUNT))
        .thenReturn(new UserAccount(9L, OPERATOR_ACCOUNT, "KOVIL", "ko", null, null));
    doThrow(new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.AUTH_FORBIDDEN, "not owned"))
        .when(media)
        .requireReadyOwned(1L, MediaPurpose.COMMUNITY, List.of(photo));
    OperatorPostRequest request = new OperatorPostRequest("OOTD", "Layers", null, photo, false);

    assertThatThrownBy(() -> service().create(STAFF, request))
        .isInstanceOf(ApiException.class)
        .hasMessage("not owned");
    verify(community, never()).createOperatorPost(anyLong(), any());
  }

  @Test
  void unpinRejectsPostsThatAreNotOperatorPosts() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));
    when(operator.setPinned(eq(5L), eq(false))).thenReturn(0);

    assertThatThrownBy(() -> service().setPinned(STAFF, POST, false))
        .isInstanceOf(ApiException.class)
        .hasMessage("Operator post not found");
  }

  @Test
  void pinWritesAuditRow() {
    when(posts.postRef(POST)).thenReturn(Optional.of(new PostRef(5L, 9L, "VISIBLE")));
    when(operator.setPinned(5L, true)).thenReturn(1);

    service().setPinned(STAFF, POST, true);

    verify(audit).append(any(AuditEvent.class));
  }
}
