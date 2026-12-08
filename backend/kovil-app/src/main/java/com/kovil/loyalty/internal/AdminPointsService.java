package com.kovil.loyalty.internal;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.loyalty.api.LoyaltyDtos.AdjustRequest;
import com.kovil.loyalty.api.LoyaltyDtos.AdjustResult;
import com.kovil.loyalty.api.LoyaltyDtos.PointsSummary;
import com.kovil.loyalty.api.LoyaltyDtos.PolicyView;
import com.kovil.shared.security.Actor;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff points console (A-12, A-13). Grants and reclaims post through the same ledger as member
 * activity, keyed by the Idempotency-Key header, and each one writes an audit row in its
 * transaction.
 */
@Service
public class AdminPointsService {

  static final int MAX_KEY_LENGTH = 128;
  static final String AUDIT_GRANT = "POINTS_ADMIN_GRANT";
  static final String AUDIT_RECLAIM = "POINTS_ADMIN_RECLAIM";

  private final LoyaltyLedger ledger;
  private final LoyaltyQueryRepository queries;
  private final LoyaltyPointsProperties props;
  private final AuditWriter audit;
  private final ObjectMapper json;

  AdminPointsService(
      LoyaltyLedger ledger,
      LoyaltyQueryRepository queries,
      LoyaltyPointsProperties props,
      AuditWriter audit,
      ObjectMapper json) {
    this.ledger = ledger;
    this.queries = queries;
    this.props = props;
    this.audit = audit;
    this.json = json;
  }

  @Transactional(readOnly = true)
  public PolicyView policy() {
    return new PolicyView(
        props.minUsePoints(),
        props.reviewTextPoints(),
        props.reviewPhotoPoints(),
        props.reviewMinChars(),
        props.ootdPoints(),
        props.commentPoints(),
        props.commentDailyMax(),
        props.reclaimWindowDays(),
        LoyaltyPolicy.EXPIRY_MONTHS);
  }

  @Transactional(readOnly = true)
  public PointsSummary summary() {
    return queries.summary();
  }

  /** Manual grant. A replayed Idempotency-Key posts nothing and reports applied=false. */
  @Transactional
  public AdjustResult grant(Actor actor, long userId, String key, AdjustRequest req) {
    requireMember(userId);
    requireAmount(req.points());
    boolean applied =
        ledger.earn(userId, LoyaltyLedger.ADMIN_GRANT, sourceKey("admin-grant", key), req.points());
    if (applied) {
      record(actor, AUDIT_GRANT, userId, req);
    }
    return result(userId, applied);
  }

  /** Manual reclaim of improperly earned points. Owed amounts block spend until repaid. */
  @Transactional
  public AdjustResult reclaim(Actor actor, long userId, String key, AdjustRequest req) {
    requireMember(userId);
    requireAmount(req.points());
    boolean applied = ledger.reverseEarned(userId, sourceKey("admin-reclaim", key), req.points());
    if (applied) {
      record(actor, AUDIT_RECLAIM, userId, req);
    }
    return result(userId, applied);
  }

  /**
   * Scopes the caller's key to one operation so the same key can be reused across grant and
   * reclaim.
   */
  static String sourceKey(String operation, String idempotencyKey) {
    if (idempotencyKey == null || idempotencyKey.isBlank()) {
      throw LoyaltyErrors.invalid("Idempotency-Key header is required");
    }
    if (idempotencyKey.length() > MAX_KEY_LENGTH) {
      throw LoyaltyErrors.invalid("Idempotency-Key is too long");
    }
    return operation + ":" + idempotencyKey;
  }

  static void requireAmount(long points) {
    if (points <= 0 || points > LoyaltyPolicy.MAX_ADJUST_POINTS) {
      throw LoyaltyErrors.invalid(
          "points must be between 1 and " + LoyaltyPolicy.MAX_ADJUST_POINTS);
    }
  }

  private void requireMember(long userId) {
    if (!queries.userExists(userId)) {
      throw LoyaltyErrors.memberNotFound();
    }
  }

  private AdjustResult result(long userId, boolean applied) {
    long balance = queries.account(userId).map(LoyaltyQueryRepository.Account::balance).orElse(0L);
    return new AdjustResult(balance, applied);
  }

  private void record(Actor actor, String action, long userId, AdjustRequest req) {
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            action,
            "user",
            String.valueOf(userId),
            null,
            null,
            detail(req)));
  }

  private String detail(AdjustRequest req) {
    try {
      return json.writeValueAsString(Map.of("points", req.points(), "reason", req.reason()));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("audit detail serialization failed", e);
    }
  }
}
