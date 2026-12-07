package com.kovil.likes.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.likes.internal.FollowRepository.ShopRef;
import com.kovil.shared.id.Ids;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FollowServiceTest {

  private static final UUID SHOP = Ids.newUuidV7();
  private static final long BUYER = 1L;
  private static final long SELLER = 2L;

  private final FollowRepository repo = mock(FollowRepository.class);
  private final RateLimiter limiter = mock(RateLimiter.class);
  private final FollowService service = new FollowService(repo, limiter);

  @Test
  void followBumpsShopCounterUpWhenNewRow() {
    when(repo.approvedShop(SHOP)).thenReturn(Optional.of(new ShopRef(SELLER, SHOP, "shop", 0)));
    when(repo.insertFollow(BUYER, SELLER)).thenReturn(true);

    service.follow(BUYER, SHOP);

    verify(repo).bumpFollowerCount(SELLER, 1);
  }

  @Test
  void repeatFollowIsNoOp() {
    when(repo.approvedShop(SHOP)).thenReturn(Optional.of(new ShopRef(SELLER, SHOP, "shop", 3)));
    when(repo.insertFollow(BUYER, SELLER)).thenReturn(false);

    service.follow(BUYER, SHOP);

    verify(repo, never()).bumpFollowerCount(anyLong(), anyInt());
  }

  @Test
  void sellerCannotFollowOwnShop() {
    when(repo.approvedShop(SHOP)).thenReturn(Optional.of(new ShopRef(SELLER, SHOP, "shop", 0)));

    assertThatThrownBy(() -> service.follow(SELLER, SHOP)).isInstanceOf(ApiException.class);
    verify(repo, never()).insertFollow(anyLong(), anyLong());
  }

  @Test
  void unfollowBumpsShopCounterDownWhenRowRemoved() {
    when(repo.anyShop(SHOP)).thenReturn(Optional.of(new ShopRef(SELLER, SHOP, "shop", 1)));
    when(repo.deleteFollow(BUYER, SELLER)).thenReturn(true);

    service.unfollow(BUYER, SHOP);

    verify(repo).bumpFollowerCount(SELLER, -1);
  }
}
