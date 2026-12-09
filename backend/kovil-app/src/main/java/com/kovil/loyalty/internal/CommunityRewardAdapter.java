package com.kovil.loyalty.internal;

import com.kovil.community.api.CommunityRewards;
import com.kovil.community.api.CommunityRewards.CommentReward;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Loyalty's side of the community reward port. Each grant is keyed, so a replay posts nothing. */
@Component
class CommunityRewardAdapter implements CommunityRewards {

  private final LoyaltyService loyalty;

  CommunityRewardAdapter(LoyaltyService loyalty) {
    this.loyalty = loyalty;
  }

  @Override
  public long ootdReward(long authorId, UUID postId) {
    return loyalty.earnOotd(authorId, postId);
  }

  @Override
  public CommentReward commentReward(long authorId, long commentId) {
    return loyalty.earnComment(authorId, commentId);
  }
}
