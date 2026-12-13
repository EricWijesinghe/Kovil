package com.kovil.sellerhome.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.chat.api.SellerChatQuery;
import com.kovil.order.api.SellerOrderTodoQuery;
import com.kovil.seller.api.SellerClaimQuery;
import com.kovil.sellerhome.api.SellerDashboardSummary;
import org.junit.jupiter.api.Test;

class SellerDashboardServiceTest {

  private static final long SELLER = 42L;

  @Test
  void combinesEachModulesCountsForTheCallerOnly() {
    // Arrange
    var orders = mock(SellerOrderTodoQuery.class);
    var claims = mock(SellerClaimQuery.class);
    var chats = mock(SellerChatQuery.class);
    when(orders.counts(SELLER)).thenReturn(new SellerOrderTodoQuery.Counts(7, 10, 5, 1));
    when(claims.openCount(SELLER)).thenReturn(2L);
    when(chats.awaitingReplyCount(SELLER)).thenReturn(4L);
    var service = new SellerDashboardService(orders, claims, chats);

    // Act
    var summary = service.summary(SELLER);

    // Assert
    assertThat(summary).isEqualTo(new SellerDashboardSummary(7, 10, 5, 1, 2, 4));
  }
}
