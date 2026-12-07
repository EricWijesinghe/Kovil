package com.kovil.taxinvoice.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Per-seller commission totals from seller_settlement, and the statement rows they produce. */
@Repository
class StatementRepository {

  record SellerTotals(
      long sellerId, String bizRegNo, String shopName, int orders, long gross, long commission) {}

  private final JdbcClient jdbc;

  StatementRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<SellerTotals> sellerTotals(Instant from, Instant to) {
    return jdbc.sql(
            "SELECT ss.seller_id, sp.biz_reg_no, sp.shop_name, COUNT(*) AS orders,"
                + " SUM(ss.gross_krw) AS gross, SUM(ss.commission_krw) AS commission"
                + " FROM seller_settlement ss JOIN seller_profiles sp ON sp.user_id = ss.seller_id"
                + " WHERE ss.created_at >= :from AND ss.created_at < :to"
                + " AND ss.status <> 'REVERSED'"
                + " GROUP BY ss.seller_id, sp.biz_reg_no, sp.shop_name")
        .param("from", Timestamp.from(from))
        .param("to", Timestamp.from(to))
        .query(
            (rs, n) ->
                new SellerTotals(
                    rs.getLong("seller_id"),
                    rs.getString("biz_reg_no"),
                    rs.getString("shop_name"),
                    rs.getInt("orders"),
                    rs.getLong("gross"),
                    rs.getLong("commission")))
        .list();
  }

  /** Returns false when the seller already has a statement for the month. */
  boolean insertStatement(
      UUID id, long sellerId, LocalDate month, int orders, long gross, long commission) {
    return jdbc.sql(
                "INSERT INTO commission_statement (id, seller_id, period_month, order_count,"
                    + " gross_krw, commission_krw) VALUES (:id, :seller, :month, :orders, :gross,"
                    + " :commission) ON CONFLICT (seller_id, period_month) DO NOTHING")
            .param("id", id)
            .param("seller", sellerId)
            .param("month", month)
            .param("orders", orders)
            .param("gross", gross)
            .param("commission", commission)
            .update()
        == 1;
  }
}
