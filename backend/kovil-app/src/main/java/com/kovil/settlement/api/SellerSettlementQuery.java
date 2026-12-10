package com.kovil.settlement.api;

import com.kovil.settlement.api.SettlementDtos.FeeNoticeView;
import com.kovil.settlement.api.SettlementDtos.SettlementStatementView;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Read model of seller settlement lines. Other modules (sales graph, statements) read through this
 * port and must not query seller_settlement themselves. Dates are inclusive Asia/Seoul days.
 */
public interface SellerSettlementQuery {

  /** Totals plus at most lineLimit lines, newest first. Totals are not affected by lineLimit. */
  SettlementStatementView statement(long sellerId, LocalDate from, LocalDate to, int lineLimit);

  /** Published fee-rate changes still relevant at now (S-34), newest effective date first. */
  List<FeeNoticeView> feeNotices(Instant now);
}
