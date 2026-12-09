package com.kovil.seller.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.seller.api.SellerClaimQuery;
import com.kovil.seller.api.SellerOrderQuery;
import com.kovil.seller.api.SellerWithdrawalDtos.WithdrawalView;
import com.kovil.seller.api.SellerWithdrawalRequested;
import com.kovil.seller.api.SettlementHoldQuery;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller leave-the-platform request. Blocked while orders, claims or settlement holds are open. */
@Service
public class SellerWithdrawalService {

  private final SellerWithdrawalRepository repo;
  private final SellerOrderQuery orders;
  private final SellerClaimQuery claims;
  private final SettlementHoldQuery holds;
  private final AuditWriter audit;
  private final ApplicationEventPublisher events;

  public SellerWithdrawalService(
      SellerWithdrawalRepository repo,
      SellerOrderQuery orders,
      SellerClaimQuery claims,
      SettlementHoldQuery holds,
      AuditWriter audit,
      ApplicationEventPublisher events) {
    this.repo = repo;
    this.orders = orders;
    this.claims = claims;
    this.holds = holds;
    this.audit = audit;
    this.events = events;
  }

  @Transactional(readOnly = true)
  public WithdrawalView status(long sellerId) {
    OpenItems open = openItems(sellerId);
    return repo.findOpenSince(sellerId)
        .map(since -> view(since, open))
        .orElseGet(() -> view(null, open));
  }

  @Transactional
  public WithdrawalView request(Actor actor) {
    long sellerId = actor.userId();
    if (repo.findOpenSince(sellerId).isPresent()) {
      throw alreadyRequested();
    }
    OpenItems open = openItems(sellerId);
    if (!open.clear()) {
      throw new ApiException(HttpStatus.CONFLICT, ErrorCode.WITHDRAWAL_BLOCKED, open.summary());
    }
    UUID id = Ids.newUuidV7();
    Instant since = insert(id, sellerId);
    events.publishEvent(new SellerWithdrawalRequested(sellerId));
    audit.append(
        new AuditEvent(
            sellerId,
            actor.highestRole().orElse(null),
            "SELLER_WITHDRAWAL_REQUESTED",
            "seller_withdrawal",
            id.toString(),
            null,
            null,
            null));
    return view(since, open);
  }

  private static WithdrawalView view(Instant requestedAt, OpenItems open) {
    if (requestedAt == null) {
      return WithdrawalView.active(open.orders(), open.claims(), open.settlementHolds());
    }
    return WithdrawalView.requested(
        requestedAt, open.orders(), open.claims(), open.settlementHolds());
  }

  private Instant insert(UUID id, long sellerId) {
    try {
      return repo.insertRequested(id, sellerId);
    } catch (DuplicateKeyException e) {
      // The partial unique index lost a race with a concurrent request for the same seller.
      throw alreadyRequested();
    }
  }

  private OpenItems openItems(long sellerId) {
    return new OpenItems(
        orders.openCount(sellerId), claims.openCount(sellerId), holds.openHoldCount(sellerId));
  }

  private static ApiException alreadyRequested() {
    return new ApiException(
        HttpStatus.CONFLICT,
        ErrorCode.WITHDRAWAL_ALREADY_REQUESTED,
        "A withdrawal request is already open for this seller");
  }
}
