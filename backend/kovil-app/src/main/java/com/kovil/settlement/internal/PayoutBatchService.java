package com.kovil.settlement.internal;

import com.kovil.settlement.api.SettlementDtos.BatchView;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Weekly payout batch: one proposal per approved seller with an account, capped at 100 (Toss
 * limit).
 */
@Service
public class PayoutBatchService {

  static final int MAX_BATCH = 100;

  private final SellerDirectory sellers;
  private final PayoutService payouts;
  private final PayoutRepository repository;

  PayoutBatchService(SellerDirectory sellers, PayoutService payouts, PayoutRepository repository) {
    this.sellers = sellers;
    this.payouts = payouts;
    this.repository = repository;
  }

  public BatchView propose(Actor actor) {
    UUID batchId = Ids.newUuidV7();
    repository.insertBatch(batchId, actor.userId());
    int proposed = 0;
    for (long sellerId : sellers.batchCandidates(MAX_BATCH)) {
      if (payouts.proposeForBatch(actor, batchId, sellerId)) {
        proposed++;
      }
    }
    repository.setBatchCount(batchId, proposed);
    return new BatchView(batchId, proposed);
  }
}
