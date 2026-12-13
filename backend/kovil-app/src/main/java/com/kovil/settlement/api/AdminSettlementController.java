package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.FINANCE_SETTLEMENT_READ;
import static com.kovil.settlement.api.SettlementPermissions.FINANCE_SETTLEMENT_WRITE;
import static com.kovil.settlement.api.SettlementPermissions.PAYOUT_PROPOSE;
import static com.kovil.settlement.api.SettlementPermissions.RECONCILE;

import com.kovil.settlement.api.SettlementDtos.BatchView;
import com.kovil.settlement.api.SettlementDtos.ReconciliationReport;
import com.kovil.settlement.api.SettlementDtos.WeeklySellers;
import com.kovil.settlement.api.SettlementDtos.WeeklyStatement;
import com.kovil.settlement.internal.ReconciliationService;
import com.kovil.settlement.internal.WeeklyStatementService;
import com.kovil.settlement.internal.WeeklyStatementService.Created;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/settlement")
public class AdminSettlementController {

  private static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private final ReconciliationService reconciliation;
  private final WeeklyStatementService weekly;
  private final Clock clock;

  AdminSettlementController(
      ReconciliationService reconciliation, WeeklyStatementService weekly, Clock clock) {
    this.reconciliation = reconciliation;
    this.weekly = weekly;
    this.clock = clock;
  }

  /** Day in Asia/Seoul. Defaults to today when omitted. */
  @GetMapping("/reconciliation")
  @PreAuthorize("hasAuthority('" + RECONCILE + "')")
  public ReconciliationReport reconciliation(
      @RequestParam(value = "date", required = false) LocalDate date) {
    return reconciliation.report(date == null ? LocalDate.now(clock.withZone(KST)) : date);
  }

  /** Read-only per-seller rows of the weekly statement (no payout is proposed here). */
  @GetMapping("/weekly/sellers")
  @PreAuthorize("hasAuthority('" + FINANCE_SETTLEMENT_READ + "')")
  public WeeklySellers weeklySellers(
      @RequestParam(value = "date", required = false) LocalDate date) {
    return weekly.sellers(date == null ? LocalDate.now(clock.withZone(KST)) : date);
  }

  /** Weekly statement (Monday to Monday, Asia/Seoul) containing {@code date}; default this week. */
  @GetMapping("/weekly")
  @PreAuthorize("hasAuthority('" + FINANCE_SETTLEMENT_READ + "')")
  public WeeklyStatement weekly(@RequestParam(value = "date", required = false) LocalDate date) {
    return weekly.weekOf(date == null ? LocalDate.now(clock.withZone(KST)) : date);
  }

  /**
   * Saves the statement of the week containing {@code date}. 201 when written, 200 when already
   * saved.
   */
  @PostMapping("/weekly")
  @PreAuthorize("hasAuthority('" + FINANCE_SETTLEMENT_WRITE + "')")
  public ResponseEntity<WeeklyStatement> saveWeekly(
      Authentication authentication,
      @RequestParam(value = "date", required = false) LocalDate date) {
    Created saved =
        weekly.create(
            Actor.from(authentication), date == null ? LocalDate.now(clock.withZone(KST)) : date);
    return ResponseEntity.status(saved.created() ? HttpStatus.CREATED : HttpStatus.OK)
        .body(saved.statement());
  }

  /** Proposes the payout batch for a saved week and links it to that statement. */
  @PostMapping("/weekly/{weekStart}/payout-batch")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(
      "hasAuthority('" + FINANCE_SETTLEMENT_WRITE + "') and hasAuthority('" + PAYOUT_PROPOSE + "')")
  public BatchView proposePayout(Authentication authentication, @PathVariable LocalDate weekStart) {
    return weekly.proposePayout(Actor.from(authentication), weekStart);
  }
}
