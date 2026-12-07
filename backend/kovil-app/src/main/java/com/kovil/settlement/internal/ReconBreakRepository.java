package com.kovil.settlement.internal;

import com.kovil.settlement.api.ReconBreakView;
import com.kovil.shared.id.Ids;
import java.sql.Date;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * recon_break rows. One OPEN row per day and kind; a RESOLVED row is never reopened by a re-run, so
 * a human decision is not overwritten by the job.
 */
@Repository
class ReconBreakRepository {

  private static final String SELECT =
      "SELECT id, business_day, kind, ledger_krw, provider_krw, delta_krw, status, detected_at"
          + " FROM recon_break";

  private final JdbcClient jdbc;

  ReconBreakRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void upsertOpen(LocalDate day, String kind, long ledgerKrw, long providerKrw) {
    jdbc.sql(
            """
            INSERT INTO recon_break (id, business_day, kind, ledger_krw, provider_krw)
            VALUES (:id, :d, :k, :l, :p)
            ON CONFLICT (business_day, kind) DO UPDATE
               SET ledger_krw = EXCLUDED.ledger_krw,
                   provider_krw = EXCLUDED.provider_krw,
                   detected_at = now()
             WHERE recon_break.status = 'OPEN'
            """)
        .param("id", Ids.newUuidV7())
        .param("d", Date.valueOf(day))
        .param("k", kind)
        .param("l", ledgerKrw)
        .param("p", providerKrw)
        .update();
  }

  List<ReconBreakView> list(String status, int limit) {
    return jdbc.sql(SELECT + " WHERE status = :st ORDER BY business_day DESC, kind LIMIT :lim")
        .param("st", status)
        .param("lim", limit)
        .query(
            (rs, n) ->
                new ReconBreakView(
                    rs.getObject("id", UUID.class),
                    rs.getObject("business_day", LocalDate.class),
                    rs.getString("kind"),
                    rs.getLong("ledger_krw"),
                    rs.getLong("provider_krw"),
                    rs.getLong("delta_krw"),
                    status,
                    rs.getObject("detected_at", OffsetDateTime.class).toInstant()))
        .list();
  }
}
