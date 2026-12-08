package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementSource;
import com.kovil.settlement.api.SettlementSource.SoldLine;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Daily 09:30 KST job: the day before's provider sales total against the ledger's payment_confirmed
 * clearing postings. Mismatch writes an OPEN recon_break row and posts an ops alert. Skipped when
 * no real provider is configured.
 */
@Component
class ReconBreakJob {

  static final String KIND_PG_TOTAL = "PG_TOTAL_MISMATCH";
  static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private static final Logger LOG = LoggerFactory.getLogger(ReconBreakJob.class);

  private final SettlementSource source;
  private final ReconciliationService reconciliation;
  private final ReconBreakRepository breaks;
  private final ReconBreakAlerter alerter;
  private final Clock clock;

  ReconBreakJob(
      SettlementSource source,
      ReconciliationService reconciliation,
      ReconBreakRepository breaks,
      ReconBreakAlerter alerter,
      Clock clock) {
    this.source = source;
    this.reconciliation = reconciliation;
    this.breaks = breaks;
    this.alerter = alerter;
    this.clock = clock;
  }

  @HeartbeatJob(value = "settlement-recon-break", maxLagMinutes = 1560)
  @Scheduled(cron = "0 30 9 * * *", zone = "Asia/Seoul")
  void runDaily() {
    run(LocalDate.now(clock.withZone(KST)).minusDays(1));
  }

  /** Returns true when a break was recorded. */
  boolean run(LocalDate day) {
    Optional<List<SoldLine>> sold = source.soldOn(day);
    if (sold.isEmpty()) {
      LOG.info("recon skipped for {}: no settlement provider configured", day);
      return false;
    }
    long ledgerKrw = reconciliation.report(day).pgClearingPostedKrw();
    long providerKrw = sold.get().stream().mapToLong(SoldLine::amountKrw).sum();
    if (ledgerKrw == providerKrw) {
      return false;
    }
    breaks.upsertOpen(day, KIND_PG_TOTAL, ledgerKrw, providerKrw);
    String message =
        "recon break %s kind=%s ledgerKrw=%d providerKrw=%d"
            .formatted(day, KIND_PG_TOTAL, ledgerKrw, providerKrw);
    LOG.warn(message);
    alerter.alert(message);
    return true;
  }
}
