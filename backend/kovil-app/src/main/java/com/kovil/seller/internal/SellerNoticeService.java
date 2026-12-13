package com.kovil.seller.internal;

import com.kovil.seller.api.SellerNoticeDtos.FeeChangeNotice;
import com.kovil.seller.api.SellerNoticeDtos.SellerNotices;
import com.kovil.seller.api.SellerNoticeDtos.WarningItem;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Reads the seller's notice feed: future fee policies (platform-wide) and the caller's WARN
 * history.
 */
@Service
public class SellerNoticeService {

  private static final int FEE_LIMIT = 20;
  private static final int WARNING_LIMIT = 50;

  private final JdbcClient jdbc;
  private final Clock clock;

  public SellerNoticeService(JdbcClient jdbc, Clock clock) {
    this.jdbc = jdbc;
    this.clock = clock;
  }

  public SellerNotices forSeller(long userId) {
    List<FeeChangeNotice> fees =
        jdbc.sql(
                "SELECT category_id, rate_bp, pg_pass_through_bp, effective_from FROM fee_policy"
                    + " WHERE effective_from > :now ORDER BY effective_from LIMIT :limit")
            .param("now", Timestamp.from(clock.instant()))
            .param("limit", FEE_LIMIT)
            .query(SellerNoticeService::feeChange)
            .list();
    List<WarningItem> warnings =
        jdbc.sql(
                "SELECT id, reason, status, created_at FROM trust_sanction"
                    + " WHERE subject_user_id = :user AND kind = 'WARN'"
                    + " ORDER BY created_at DESC LIMIT :limit")
            .param("user", userId)
            .param("limit", WARNING_LIMIT)
            .query(SellerNoticeService::warning)
            .list();
    long count =
        jdbc.sql(
                "SELECT count(*) FROM trust_sanction WHERE subject_user_id = :user AND kind = 'WARN'")
            .param("user", userId)
            .query(Long.class)
            .single();
    return new SellerNotices(
        fees, warnings, count, SellerPenaltyPolicy.WARNINGS_BEFORE_EXPOSURE_BLOCK);
  }

  private static FeeChangeNotice feeChange(ResultSet rs, int row) throws SQLException {
    return new FeeChangeNotice(
        rs.getObject("category_id", Long.class),
        rs.getInt("rate_bp"),
        rs.getInt("pg_pass_through_bp"),
        rs.getTimestamp("effective_from").toInstant());
  }

  private static WarningItem warning(ResultSet rs, int row) throws SQLException {
    return new WarningItem(
        rs.getObject("id", UUID.class),
        rs.getString("reason"),
        rs.getString("status"),
        rs.getTimestamp("created_at").toInstant());
  }
}
