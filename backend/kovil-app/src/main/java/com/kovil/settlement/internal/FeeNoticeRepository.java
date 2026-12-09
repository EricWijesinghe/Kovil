package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.FeeNoticeView;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Read-only scheduled fee changes. Writes stay in FeePolicyAdminRepository. */
@Repository
class FeeNoticeRepository {

  private final JdbcClient jdbc;

  FeeNoticeRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<FeeNoticeView> scheduledAfter(Instant now) {
    return jdbc.sql(
            """
            SELECT p.id, c.slug, p.rate_bp, p.effective_from
              FROM fee_policy p
              LEFT JOIN categories c ON c.id = p.category_id
             WHERE p.effective_from > :now
             ORDER BY p.effective_from, p.id""")
        .param("now", Timestamp.from(now))
        .query(
            (rs, n) ->
                new FeeNoticeView(
                    rs.getObject("id", java.util.UUID.class),
                    rs.getString("slug"),
                    rs.getInt("rate_bp"),
                    rs.getTimestamp("effective_from").toInstant()))
        .list();
  }
}
