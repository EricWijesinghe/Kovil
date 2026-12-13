package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.SellerOrder;
import com.kovil.order.api.OrderDtos.SellerOrderCounts;
import com.kovil.order.api.OrderDtos.SellerOrderListItem;
import com.kovil.order.internal.SellerOrderListRepository.ListRow;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.Limit;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller order list for the PC table and the app: status tab, period, search, tab counts. */
@Service
public class SellerOrderListService {

  private final SellerOrderListRepository repo;
  private final OrderViews views;

  SellerOrderListService(SellerOrderListRepository repo, OrderViews views) {
    this.repo = repo;
    this.views = views;
  }

  @Transactional(readOnly = true)
  public CursorPage<SellerOrderListItem> list(
      long sellerId, String status, String since, String search, String cursor, Integer limit) {
    SellerOrderListFilter filter = SellerOrderListFilter.of(status, since, search);
    int size = Limit.clamp(limit);
    List<ListRow> rows = repo.page(sellerId, filter, OrderViews.afterId(cursor), size + 1);
    return CursorPage.of(rows.stream().map(this::item).toList(), size, i -> i.id().toString());
  }

  @Transactional(readOnly = true)
  public SellerOrderCounts counts(long sellerId) {
    return repo.counts(sellerId);
  }

  private SellerOrderListItem item(ListRow row) {
    SellerOrder group = views.sellerView(row.group());
    return new SellerOrderListItem(
        group.id(),
        group.status(),
        group.subtotalKrw(),
        group.items(),
        group.shipment(),
        dispatchDue(row),
        row.orderNo(),
        row.paidAt(),
        row.paymentMethod());
  }

  /** 발송 기한 while the group still waits for a waybill; null once shipped or never paid. */
  static Instant dispatchDue(ListRow row) {
    OrderState status = row.group().status();
    boolean awaitingWaybill =
        (status == OrderState.PAID || status == OrderState.PREPARING)
            && row.group().trackingNo() == null;
    if (!awaitingWaybill || row.paidAt() == null) {
      return null;
    }
    return TrackingAnomaly.dispatchDeadline(row.paidAt(), row.dispatchDays());
  }
}
