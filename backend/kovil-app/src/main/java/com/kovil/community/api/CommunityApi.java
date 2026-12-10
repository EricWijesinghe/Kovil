package com.kovil.community.api;

import com.kovil.community.api.CommunityDtos.CommentView;
import com.kovil.community.api.CommunityDtos.CreatedComment;
import com.kovil.community.api.CommunityDtos.CreatedPost;
import com.kovil.community.api.CommunityDtos.NewComment;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.api.CommunityDtos.PostView;
import com.kovil.shared.web.CursorPage;
import java.util.UUID;

/**
 * Service API for posts and comments. Other modules (points, chat, onboarding) consume this
 * surface; change its shape only with a coordinated release. Pass {@link
 * CommunityPermissions#NO_VIEWER} for guests.
 */
public interface CommunityApi {

  CursorPage<PostView> listPosts(
      long viewerId, String kind, String topic, String lang, String cursor, Integer limit);

  PostView findPost(long viewerId, UUID postId, String lang);

  /** OOTD posts that tag the product (product detail page). */
  CursorPage<PostView> listOotdForProduct(
      long viewerId, UUID productId, String lang, String cursor, Integer limit);

  CreatedPost createPost(long authorId, NewPost request);

  /**
   * Operator posts only: the caller has already checked that the photo was uploaded by the staff
   * member publishing it, because the operator account does not own that upload.
   */
  CreatedPost createOperatorPost(long operatorId, NewPost request);

  void editPost(long authorId, UUID postId, String body);

  void deletePost(long authorId, UUID postId);

  CursorPage<CommentView> listComments(
      long viewerId, UUID postId, String lang, String cursor, Integer limit);

  CreatedComment addComment(long authorId, UUID postId, NewComment request);

  void deleteComment(long authorId, UUID commentId);
}
