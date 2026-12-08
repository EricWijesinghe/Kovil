package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.order.internal.XlsxShipmentSheet.Row;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Bulk tracking upload. Each row is applied in its own transaction, so one bad row is reported and
 * the rest still move to SHIPPED.
 */
@Service
public class SellerShipmentImport {

  /** Per-row outcome. {@code code} is null on success, otherwise an {@link ErrorCode}. */
  public record RowResult(int row, String orderNo, String code, String message) {
    public boolean ok() {
      return code == null;
    }
  }

  public record ImportReport(List<RowResult> rows) {}

  private final OrderRepository repo;
  private final SellerOrderService orders;
  private final TransactionTemplate tx;

  SellerShipmentImport(OrderRepository repo, SellerOrderService orders, TransactionTemplate tx) {
    this.repo = repo;
    this.orders = orders;
    this.tx = tx;
  }

  public ImportReport importSheet(long sellerId, byte[] xlsx) {
    List<RowResult> results = new ArrayList<>();
    for (Row row : XlsxShipmentSheet.read(xlsx)) {
      results.add(apply(sellerId, row));
    }
    return new ImportReport(results);
  }

  private RowResult apply(long sellerId, Row row) {
    if (row.orderNo().isEmpty() || row.carrierCode().isEmpty() || row.trackingNo().isEmpty()) {
      return failed(
          row, ErrorCode.VALIDATION_FAILED, "orderNo, carrierCode and trackingNo are required");
    }
    try {
      UUID id =
          repo.sellerOrderIdByOrderNo(row.orderNo(), sellerId)
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "order not found"));
      ShipmentRequest request = new ShipmentRequest(row.carrierCode(), row.trackingNo());
      tx.executeWithoutResult(s -> orders.markShipped(sellerId, id, request));
      return new RowResult(row.rowNumber(), row.orderNo(), null, null);
    } catch (ApiException e) {
      return failed(row, e.code(), e.getMessage());
    }
  }

  private static RowResult failed(Row row, String code, String message) {
    return new RowResult(row.rowNumber(), row.orderNo(), code, message);
  }
}
