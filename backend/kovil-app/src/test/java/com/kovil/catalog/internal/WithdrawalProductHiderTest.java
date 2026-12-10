package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerWithdrawalCompleted;
import com.kovil.seller.api.SellerWithdrawalRequested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.simple.JdbcClient;

/** LIVE products of a leaving seller are paused on request and again on completion (S-35). */
class WithdrawalProductHiderTest {

  private static final long SELLER = 42L;

  private final JdbcClient jdbc = mock(JdbcClient.class);
  private final JdbcClient.StatementSpec spec = mock(JdbcClient.StatementSpec.class);
  private final WithdrawalProductHider hider = new WithdrawalProductHider(jdbc);

  @Test
  void requestPausesOnlyLiveProductsOfTheSeller() {
    stubUpdate();

    hider.onWithdrawalRequested(new SellerWithdrawalRequested(SELLER));

    assertPausedLive();
  }

  @Test
  void completionDelistsAnyRemainingLiveProducts() {
    stubUpdate();

    hider.onWithdrawalCompleted(new SellerWithdrawalCompleted(SELLER));

    assertPausedLive();
  }

  private void stubUpdate() {
    when(jdbc.sql(anyString())).thenReturn(spec);
    when(spec.param(anyString(), org.mockito.ArgumentMatchers.any())).thenReturn(spec);
    when(spec.update()).thenReturn(0);
  }

  private void assertPausedLive() {
    ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
    verify(jdbc).sql(sql.capture());
    assertThat(sql.getValue())
        .contains("SET status = 'PAUSED'")
        .contains("seller_id = :seller AND status = 'LIVE'");
    verify(spec).param("seller", SELLER);
    verify(spec).update();
  }
}
