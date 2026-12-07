package com.kovil.settlement.internal;

import com.kovil.shared.id.Ids;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Writes journals inside the caller's transaction. Idempotent per (eventType, sourceId): a second
 * call for the same source returns empty and writes nothing. The DB deferred trigger re-checks the
 * zero-sum at commit.
 */
@Component
class LedgerPoster {

  private static final String SELLER_PREFIX = LedgerAccounts.SELLER_PAYABLE_PREFIX;

  private final LedgerRepository ledger;

  LedgerPoster(LedgerRepository ledger) {
    this.ledger = ledger;
  }

  Optional<UUID> postOnce(String eventType, UUID sourceId, List<JournalLine> lines) {
    if (ledger.journalExists(eventType, sourceId)) {
      return Optional.empty();
    }
    List<JournalLine> legs = lines.stream().filter(line -> line.amountKrw() != 0).toList();
    if (legs.stream().mapToLong(JournalLine::amountKrw).sum() != 0) {
      throw new IllegalStateException("unbalanced journal: " + eventType);
    }
    UUID journalId = Ids.newUuidV7();
    ledger.insertJournal(journalId, eventType, sourceId);
    for (JournalLine leg : legs) {
      if (leg.account().startsWith(SELLER_PREFIX)) {
        ledger.ensureSellerAccount(leg.account());
      }
      ledger.insertEntry(journalId, Ids.newUuidV7(), leg.account(), leg.amountKrw());
    }
    return Optional.of(journalId);
  }
}
