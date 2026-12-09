package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.ShipmentImportResult;
import com.kovil.order.api.OrderDtos.ShipmentImportRow;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Bulk tracking entry from a courier CSV (sellerOrderId,carrierCode,trackingNo). Each row runs in
 * its own transaction through SellerOrderService, so a refused row never blocks the others.
 * shortcut: CSV only, not .xlsx; Excel saves the template as CSV. Add an xlsx reader when needed.
 */
@Service
public class ShipmentImport {

  static final int MAX_ROWS = 200;
  private static final String HEADER_PREFIX = "sellerorderid";
  private static final int COLUMNS = 3;

  private final SellerOrderService orders;

  ShipmentImport(SellerOrderService orders) {
    this.orders = orders;
  }

  /** Saves each valid row and reports the reason for each refused one, in file order. */
  public ShipmentImportResult importCsv(long sellerId, String csv) {
    List<String> rows = dataRows(csv);
    List<ShipmentImportRow> results = new ArrayList<>(rows.size());
    for (int i = 0; i < rows.size(); i++) {
      results.add(importRow(sellerId, i + 1, rows.get(i)));
    }
    return new ShipmentImportResult(results);
  }

  private ShipmentImportRow importRow(long sellerId, int number, String line) {
    String[] cells = line.split(",", -1);
    if (cells.length != COLUMNS) {
      return refused(number, "", "Expected sellerOrderId,carrierCode,trackingNo");
    }
    String sellerOrderId = cells[0].trim();
    try {
      orders.markShipped(
          sellerId,
          UUID.fromString(sellerOrderId),
          new ShipmentRequest(cells[1].trim(), cells[2].trim()));
      return new ShipmentImportRow(number, sellerOrderId, true, null);
    } catch (ApiException e) {
      return refused(number, sellerOrderId, e.getMessage());
    } catch (IllegalArgumentException e) {
      return refused(number, sellerOrderId, "sellerOrderId is not a valid id");
    }
  }

  private static List<String> dataRows(String csv) {
    if (csv == null || csv.isBlank()) {
      throw invalid("csv is required");
    }
    List<String> lines =
        csv.replace("﻿", "").lines().map(String::strip).filter(l -> !l.isEmpty()).toList();
    List<String> rows =
        !lines.isEmpty() && lines.get(0).toLowerCase(Locale.ROOT).startsWith(HEADER_PREFIX)
            ? lines.subList(1, lines.size())
            : lines;
    if (rows.isEmpty()) {
      throw invalid("csv has no tracking rows");
    }
    if (rows.size() > MAX_ROWS) {
      throw invalid("csv allows at most " + MAX_ROWS + " rows");
    }
    return rows;
  }

  private static ShipmentImportRow refused(int number, String sellerOrderId, String reason) {
    return new ShipmentImportRow(number, sellerOrderId, false, reason);
  }

  private static ApiException invalid(String message) {
    return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, message);
  }
}
