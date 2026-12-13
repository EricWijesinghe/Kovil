package com.kovil.returns.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnStatus;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BR-30 (전자상거래법 제18조): a RETURN that arrived back at the seller and was neither passed nor failed
 * within 3 Korean business days is refunded automatically, through the same path as an inspection
 * pass. Each row runs in its own transaction under the return row lock, and re-checks status and
 * deadline there, so a seller decision that lands first wins and nothing refunds twice.
 */
@Service
class ReturnAutoRefundService {

  private static final Logger LOG = LoggerFactory.getLogger(ReturnAutoRefundService.class);

  static final String NOTE = "자동 환불: 반품 도착 후 3영업일 내 검수 미처리 (BR-30)";
  static final String AUDIT_ACTION = "return.auto_refunded";
  static final String TARGET_TYPE = "return_request";

  /**
   * Calendar prefilter: 3 business days after the arrival day always span at least 3 calendar days
   * past the arrival instant. {@link BusinessDays#autoRefundDue} is the real check.
   */
  static final Duration PREFILTER = Duration.ofDays(BusinessDays.AUTO_REFUND_BUSINESS_DAYS);

  /** Page size of the due scan; the job pages on, so failing rows cannot starve later ones. */
  static final int BATCH = 100;

  private final ReturnRepository repo;
  private final ReturnRefunder refunder;
  private final NotifyApi notify;
  private final AuditWriter audit;
  private final Set<LocalDate> holidays;

  ReturnAutoRefundService(
      ReturnRepository repo,
      ReturnRefunder refunder,
      NotifyApi notify,
      AuditWriter audit,
      @Value("${kovil.returns.extra-holidays:}") String extraHolidays) {
    this.repo = repo;
    this.refunder = refunder;
    this.notify = notify;
    this.audit = audit;
    this.holidays = BusinessDays.holidays(extraHolidays);
    int nextYear = LocalDate.now(BusinessDays.KST).getYear() + 1;
    if (holidays.stream().noneMatch(d -> d.getYear() >= nextYear)) {
      LOG.warn(
          "KR holiday table has no dates for {}: extend BusinessDays.KR_PUBLIC_HOLIDAYS or set"
              + " kovil.returns.extra-holidays, or auto refunds will count holidays as business days",
          nextYear);
    }
  }

  /**
   * One page of rows whose deadline has passed, oldest arrival first, after {@code after} (null for
   * the first page). Due time grows with arrival, so the page stops at the first row not due.
   */
  @Transactional(readOnly = true)
  public List<ReturnRepository.Arrival> duePage(Instant now, ReturnRepository.Arrival after) {
    return repo.receivedReturnsArrivedBefore(now.minus(PREFILTER), after, BATCH).stream()
        .takeWhile(a -> BusinessDays.autoRefundDue(a.receivedAt(), now, holidays))
        .toList();
  }

  /** Refunds one row if it is still undecided and past due. False when there is nothing to do. */
  @Transactional
  public boolean refundIfDue(UUID id, Instant now) {
    ReturnRow row = repo.lockById(id).orElse(null);
    if (row == null
        || row.status() != ReturnStatus.RECEIVED
        || row.kind() != ReturnKind.RETURN
        || row.receivedAt() == null
        || !BusinessDays.autoRefundDue(row.receivedAt(), now, holidays)) {
      return false;
    }
    long refundKrw = refunder.refund(row, NOTE);
    audit.append(
        new AuditEvent(
            null,
            null,
            AUDIT_ACTION,
            TARGET_TYPE,
            id.toString(),
            null,
            "{\"status\":\"RECEIVED\"}",
            "{\"status\":\"COMPLETED\",\"refundKrw\":%d,\"receivedAt\":\"%s\"}"
                .formatted(refundKrw, row.receivedAt())));
    Map<String, String> vars =
        Map.of(
            "orderNo",
            repo.orderNo(row.orderId()).orElse(row.orderId().toString()),
            "amount",
            String.valueOf(refundKrw));
    notify.enqueue(row.buyerId(), NotifyCategory.SERVICE, TemplateKey.RETURN_AUTO_REFUNDED, vars);
    notify.enqueue(row.sellerId(), NotifyCategory.SERVICE, TemplateKey.RETURN_AUTO_REFUNDED, vars);
    return true;
  }
}
