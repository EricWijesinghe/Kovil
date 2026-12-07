package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.JournalSummary;
import com.kovil.settlement.api.SettlementDtos.ReconciliationReport;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Ledger integrity plus payments-versus-ledger difference for one day. Toss settlement lines are
 * not imported yet, so the external side is the P3 payment table (shortcut, until P4 recon_break).
 */
@Service
public class ReconciliationService {

  private static final String PAYMENT_EVENT = "payment_confirmed";

  private final ReconciliationRepository repository;
  private final LedgerRepository ledger;

  ReconciliationService(ReconciliationRepository repository, LedgerRepository ledger) {
    this.repository = repository;
    this.ledger = ledger;
  }

  public ReconciliationReport report(LocalDate day) {
    List<JournalSummary> journals = repository.dailySummary(day);
    long paymentsKrw = repository.paymentsApprovedOn(day);
    long pgPostedKrw =
        journals.stream()
            .filter(j -> PAYMENT_EVENT.equals(j.eventType()))
            .mapToLong(JournalSummary::pgClearingKrw)
            .sum();
    return new ReconciliationReport(
        day,
        journals,
        ledger.unbalancedJournalCount(),
        paymentsKrw,
        pgPostedKrw,
        paymentsKrw - pgPostedKrw);
  }
}
