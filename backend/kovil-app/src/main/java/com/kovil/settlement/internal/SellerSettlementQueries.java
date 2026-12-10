package com.kovil.settlement.internal;

import com.kovil.settlement.api.SellerSettlementQuery;
import com.kovil.settlement.api.SettlementDtos.FeeNoticeView;
import com.kovil.settlement.api.SettlementDtos.SettlementStatementView;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller statement read model over seller_settlement, which is written from ledger postings. */
@Service
class SellerSettlementQueries implements SellerSettlementQuery {

  static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
  static final long MAX_PERIOD_DAYS = 366L;

  private final SettlementStatementRepository statements;

  SellerSettlementQueries(SettlementStatementRepository statements) {
    this.statements = statements;
  }

  @Override
  @Transactional(readOnly = true)
  public List<FeeNoticeView> feeNotices(Instant now) {
    return statements.feeNotices(now);
  }

  @Override
  @Transactional(readOnly = true)
  public SettlementStatementView statement(
      long sellerId, LocalDate from, LocalDate to, int lineLimit) {
    if (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) + 1 > MAX_PERIOD_DAYS) {
      throw new IllegalArgumentException("statement period must be ordered and at most a year");
    }
    var fromInstant = from.atStartOfDay(SEOUL).toInstant();
    var toInstant = to.plusDays(1).atStartOfDay(SEOUL).toInstant();
    var totals = statements.totals(sellerId, fromInstant, toInstant);
    return new SettlementStatementView(
        from,
        to,
        totals.expectedKrw(),
        totals.completedKrw(),
        totals.grossKrw(),
        totals.commissionKrw(),
        totals.pgFeeKrw(),
        statements.lines(sellerId, fromInstant, toInstant, lineLimit));
  }
}
