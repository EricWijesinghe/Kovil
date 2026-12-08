package com.kovil.settlement.api;

import com.kovil.settlement.api.SettlementDtos.SettlementStatementView;
import java.time.LocalDate;

/**
 * Read model of seller settlement lines. Other modules (sales graph, statements) read through this
 * port and must not query seller_settlement themselves. Dates are inclusive Asia/Seoul days.
 */
public interface SellerSettlementQuery {

  /** Totals plus at most lineLimit lines, newest first. Totals are not affected by lineLimit. */
  SettlementStatementView statement(long sellerId, LocalDate from, LocalDate to, int lineLimit);
}
