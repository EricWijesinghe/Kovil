package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SellerOrderListFilterTest {

  @Test
  void blankInputsMeanNoFilter() {
    SellerOrderListFilter f = SellerOrderListFilter.of(null, null, "  ");

    assertThat(f.status()).isNull();
    assertThat(f.since()).isNull();
    assertThat(f.search()).isNull();
  }

  @Test
  void parsesStatusSinceAndTrimsSearch() {
    SellerOrderListFilter f =
        SellerOrderListFilter.of("PREPARING", "2026-12-01T00:00:00Z", "  KV-2026 ");

    assertThat(f.status()).isEqualTo(OrderState.PREPARING);
    assertThat(f.since()).isEqualTo(Instant.parse("2026-12-01T00:00:00Z"));
    assertThat(f.search()).isEqualTo("KV-2026");
    assertThat(f.likePattern()).isEqualTo("%KV-2026%");
  }

  @Test
  void escapesLikeWildcardsInSearch() {
    assertThat(SellerOrderListFilter.of(null, null, "50%_off\\").likePattern())
        .isEqualTo("%50\\%\\_off\\\\%");
  }

  @Test
  void rejectsUnknownStatusBadInstantAndOverlongSearch() {
    assertThatThrownBy(() -> SellerOrderListFilter.of("SHIPPING", null, null))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> SellerOrderListFilter.of(null, "yesterday", null))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> SellerOrderListFilter.of(null, null, "x".repeat(101)))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void pendingPaymentIsNotASellerStatus() {
    assertThatThrownBy(() -> SellerOrderListFilter.of("PENDING_PAYMENT", null, null))
        .isInstanceOf(ApiException.class);
  }
}
