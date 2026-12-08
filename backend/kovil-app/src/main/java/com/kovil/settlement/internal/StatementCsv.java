package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.SettlementLineView;
import com.kovil.settlement.api.SettlementDtos.SettlementStatementView;
import java.util.StringJoiner;

/**
 * CSV statement for the seller. Every field is a UUID, enum, timestamp or integer, so no quoting or
 * formula escaping is needed; a free-text column would require both.
 */
public final class StatementCsv {

  static final String HEADER =
      "order_id,seller_order_id,created_at,status,gross_krw,commission_rate_bp,commission_krw,"
          + "pg_fee_rate_bp,pg_fee_krw,payable_krw,refunded_payable_krw,remaining_payable_krw";

  private StatementCsv() {}

  public static String render(SettlementStatementView view) {
    var out = new StringBuilder(HEADER).append('\n');
    for (SettlementLineView line : view.lines()) {
      out.append(row(line)).append('\n');
    }
    return out.toString();
  }

  private static String row(SettlementLineView line) {
    return new StringJoiner(",")
        .add(line.orderId().toString())
        .add(line.sellerOrderId().toString())
        .add(line.createdAt().toString())
        .add(line.status())
        .add(Long.toString(line.grossKrw()))
        .add(Integer.toString(line.commissionRateBp()))
        .add(Long.toString(line.commissionKrw()))
        .add(Integer.toString(line.pgFeeRateBp()))
        .add(Long.toString(line.pgFeeKrw()))
        .add(Long.toString(line.payableKrw()))
        .add(Long.toString(line.refundedPayableKrw()))
        .add(Long.toString(line.payableKrw() - line.refundedPayableKrw()))
        .toString();
  }
}
