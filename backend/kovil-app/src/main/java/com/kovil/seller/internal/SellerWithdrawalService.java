package com.kovil.seller.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.seller.api.SellerClaimQuery;
import com.kovil.seller.api.SellerOrderQuery;
import com.kovil.seller.api.SellerWithdrawalApi;
import com.kovil.seller.api.SellerWithdrawalCompleted;
import com.kovil.seller.api.SellerWithdrawalDtos.WithdrawalView;
import com.kovil.seller.api.SellerWithdrawalRequested;
import com.kovil.seller.api.SettlementHoldQuery;
import com.kovil.seller.internal.SellerWithdrawalRepository.Filed;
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
public class SellerWithdrawalService implements SellerWithdrawalApi {

  private static final String REQUESTED = "REQUESTED";
  private static final String COMPLETED = "COMPLETED";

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

  @Override
  @Transactional(readOnly = true)
  public boolean hasFiledWithdrawal(long sellerId) {
    return repo.findFiled(sellerId).isPresent();
  }

  @Transactional(readOnly = true)
  public WithdrawalView status(long sellerId) {
    OpenItems open = openItems(sellerId);
    return view(repo.findFiled(sellerId).orElse(null), open);
  }

  @Transactional
  public WithdrawalView request(Actor actor) {
    long sellerId = actor.userId();
    if (repo.findFiled(sellerId).isPresent()) {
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
    return WithdrawalView.filed(
        REQUESTED, since, open.orders(), open.claims(), open.settlementHolds());
  }

  /** Admin processing: closes an open request once no order, claim or hold is left. */
  @Transactional
  public WithdrawalView complete(UUID id, Actor admin) {
    long sellerId = repo.findSellerOf(id).orElseThrow(SellerWithdrawalService::notRequested);
    OpenItems open = openItems(sellerId);
    if (!open.clear()) {
      throw new ApiException(HttpStatus.CONFLICT, ErrorCode.WITHDRAWAL_BLOCKED, open.summary());
    }
    if (!repo.markCompleted(id)) {
      throw notRequested();
    }
    Instant since = repo.findFiled(sellerId).map(Filed::requestedAt).orElse(null);
    events.publishEvent(new SellerWithdrawalCompleted(sellerId));
    audit.append(
        new AuditEvent(
            admin.userId(),
            admin.highestRole().orElse(null),
            "SELLER_WITHDRAWAL_COMPLETED",
            "seller_withdrawal",
            id.toString(),
            null,
            null,
            null));
    return WithdrawalView.filed(
        COMPLETED, since, open.orders(), open.claims(), open.settlementHolds());
  }

  private static WithdrawalView view(Filed filed, OpenItems open) {
    if (filed == null) {
      return WithdrawalView.active(open.orders(), open.claims(), open.settlementHolds());
    }
    return WithdrawalView.filed(
        filed.status(), filed.requestedAt(), open.orders(), open.claims(), open.settlementHolds());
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
        "A withdrawal request has already been filed for this seller");
  }

  private static ApiException notRequested() {
    return new ApiException(
        HttpStatus.CONFLICT, ErrorCode.WITHDRAWAL_NOT_REQUESTED, "Withdrawal request is not open");
  }
}
