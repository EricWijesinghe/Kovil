package com.kovil.returns.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.security.Actor;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff oversight of returns: filtered list (incl. help requests) and detail. Read-only. */
@Service
public class AdminReturnService {

  private static final int DEFAULT_LIMIT = 50;
  private static final int MAX_LIMIT = 100;

  static final String OPINION_ACTION = "RETURN_SELLER_OPINION_REQUESTED";
  private static final String MASK = "*";

  private final ReturnRepository repo;
  private final UserAccounts users;
  private final NotifyApi notify;
  private final AuditWriter audit;

  AdminReturnService(
      ReturnRepository repo, UserAccounts users, NotifyApi notify, AuditWriter audit) {
    this.repo = repo;
    this.users = users;
    this.notify = notify;
    this.audit = audit;
  }

  @Transactional(readOnly = true)
  public List<ReturnView> list(
      ReturnStatus status, ReturnKind kind, Boolean helpRequested, Integer limit) {
    int size = limit == null ? DEFAULT_LIMIT : Math.clamp(limit, 1, MAX_LIMIT);
    boolean helpOnly = Boolean.TRUE.equals(helpRequested);
    return repo.listForAdmin(status, kind, helpOnly, size).stream().map(ReturnViews::of).toList();
  }

  /** Detail view: masked buyer name and photo count. Full name is never returned here. */
  @Transactional(readOnly = true)
  public ReturnView get(UUID id) {
    ReturnRow row = repo.findById(id).orElseThrow(ReturnErrors::notFound);
    String buyer =
        users
            .findById(row.buyerId())
            .map(UserAccount::displayName)
            .map(AdminReturnService::maskName)
            .orElse(null);
    return ReturnViews.of(row, repo.photoCount(id), buyer);
  }

  /**
   * A-16 "판매자 의견 요청": notifies the seller through NotifyApi and writes the audit row in the same
   * transaction. Nothing is stored on the claim.
   */
  @Transactional
  public void requestSellerOpinion(Actor actor, UUID id) {
    ReturnRow row = repo.findById(id).orElseThrow(ReturnErrors::notFound);
    notify.enqueue(
        row.sellerId(),
        NotifyCategory.SERVICE,
        TemplateKey.RETURN_OPINION_REQUESTED,
        Map.of("orderNo", row.orderId().toString()));
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            OPINION_ACTION,
            "return_request",
            id.toString(),
            null,
            null,
            "{\"sellerId\":" + row.sellerId() + "}"));
  }

  /** Keeps the first character and masks the rest; a one-character name is fully masked. */
  static String maskName(String name) {
    String trimmed = name == null ? "" : name.strip();
    if (trimmed.isEmpty()) {
      return null;
    }
    int length = trimmed.codePointCount(0, trimmed.length());
    if (length == 1) {
      return MASK;
    }
    int firstEnd = trimmed.offsetByCodePoints(0, 1);
    return trimmed.substring(0, firstEnd) + MASK.repeat(length - 1);
  }
}
