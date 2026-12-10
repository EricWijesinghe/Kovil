package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.order.api.OrderDtos.AdminSellerOrderItem;
import com.kovil.order.internal.OrderRows.OrderRow;
import com.kovil.order.internal.OrderRows.SellerOrderRow;
import com.kovil.payment.api.PaymentApi;
import com.kovil.promo.api.PromoApi;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorPage;
import com.kovil.timedeal.api.TimeDealApi;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class AdminOrderSearchTest {

  private final OrderRepository repo = mock(OrderRepository.class);
  private final PaymentApi payments = mock(PaymentApi.class);
  private final OrderService service =
      new OrderService(
          repo,
          mock(OrderViews.class),
          mock(InventoryApi.class),
          mock(ApplicationEventPublisher.class),
          mock(PromoApi.class),
          mock(TimeDealApi.class),
          payments,
          Clock.systemUTC());

  private static OrderRow orderRow(UUID id) {
    Instant now = Instant.now();
    return new OrderRow(id, "ORD-1", 7L, OrderState.PAID, 10_000L, 0L, 0L, 10_000L, now, now, now);
  }

  @Test
  void blankTermsAreIgnoredAndBuyerFilterIsForwarded() {
    UUID buyer = UUID.randomUUID();
    when(repo.adminPage(isNull(), isNull(), isNull(), isNull(), eq(buyer), isNull(), anyInt()))
        .thenReturn(List.of());

    CursorPage<?> page = service.listForStaff(" ", " ", "", null, buyer, null, null);

    assertThat(page.items()).isEmpty();
    verify(repo).adminPage(isNull(), isNull(), isNull(), isNull(), eq(buyer), isNull(), anyInt());
  }

  @Test
  void orderNumberWithForeignCharactersIsRejectedBeforeQuery() {
    assertThatThrownBy(() -> service.listForStaff(null, "1' OR '1", null, null, null, null, null))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).adminPage(any(), any(), any(), any(), any(), any(), anyInt());
  }

  @Test
  void trackingNumberTooShortIsRejected() {
    assertThatThrownBy(() -> service.listForStaff(null, null, "12", null, null, null, null))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void validTrackingNumberWithSpacesIsAccepted() {
    when(repo.adminPage(
            isNull(), isNull(), eq("2433 9901 2210"), isNull(), isNull(), isNull(), anyInt()))
        .thenReturn(List.of());

    assertThat(service.listForStaff(null, null, "2433 9901 2210", null, null, null, null).items())
        .isEmpty();
  }

  @Test
  void detailOfUnknownOrderIsNotFound() {
    UUID id = UUID.randomUUID();
    when(repo.findOrder(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.adminDetail(id)).isInstanceOf(ApiException.class);
  }

  @Test
  void detailCarriesReceiptsAndBuyerPublicId() {
    UUID id = UUID.randomUUID();
    UUID buyerPublic = UUID.randomUUID();
    when(repo.findOrder(id)).thenReturn(Optional.of(orderRow(id)));
    when(repo.sellerOrders(id)).thenReturn(List.of());
    when(repo.buyerPublicId(id)).thenReturn(buyerPublic);
    when(payments.receiptsForStaff(id)).thenReturn(List.of());

    var detail = service.adminDetail(id);

    assertThat(detail.buyerId()).isEqualTo(buyerPublic);
    assertThat(detail.orderNo()).isEqualTo("ORD-1");
    assertThat(detail.payments()).isEmpty();
  }

  @Test
  void detailCarriesSettlementRatesPerSellerGroup() {
    UUID id = UUID.randomUUID();
    UUID rated = UUID.randomUUID();
    UUID unrated = UUID.randomUUID();
    when(repo.findOrder(id)).thenReturn(Optional.of(orderRow(id)));
    when(repo.sellerOrders(id))
        .thenReturn(
            List.of(
                new SellerOrderRow(
                    rated, id, 3L, OrderState.PAID, 10_000L, null, null, null, null, null, null),
                new SellerOrderRow(
                    unrated,
                    id,
                    4L,
                    OrderState.PAID,
                    10_000L,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null)));
    when(repo.settlementRates(id))
        .thenReturn(Map.of(rated, new OrderRepository.FeeRates(300, 340)));

    var detail = service.adminDetail(id);

    assertThat(detail.sellers())
        .extracting(AdminSellerOrderItem::commissionRateBp, AdminSellerOrderItem::pgFeeRateBp)
        .containsExactly(tuple(300, 340), tuple(null, null));
  }
}
