package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.FINANCE_SETTLEMENT_READ;
import static com.kovil.settlement.api.SettlementPermissions.RECONCILE;

import com.kovil.settlement.api.SettlementDtos.ReconciliationReport;
import com.kovil.settlement.api.SettlementDtos.SellerWeekLine;
import com.kovil.settlement.api.SettlementDtos.WeeklyStatement;
import com.kovil.settlement.internal.ReconciliationService;
import com.kovil.settlement.internal.WeeklyStatementService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

  /** Weekly statement (Monday to Monday, Asia/Seoul) containing {@code date}; default this week. */
  @GetMapping("/weekly")
  @PreAuthorize("hasAuthority('" + FINANCE_SETTLEMENT_READ + "')")
  public WeeklyStatement weekly(@RequestParam(value = "date", required = false) LocalDate date) {
    return weekly.weekOf(date == null ? LocalDate.now(clock.withZone(KST)) : date);
  }

  /**
   * Per-seller lines for the week containing {@code date} (default this week), for the payout run.
   */
  @GetMapping("/weekly/sellers")
  @PreAuthorize("hasAuthority('" + FINANCE_SETTLEMENT_READ + "')")
  public List<SellerWeekLine> weeklySellers(
      @RequestParam(value = "date", required = false) LocalDate date) {
    return weekly.sellerWeek(date == null ? LocalDate.now(clock.withZone(KST)) : date);
  }
}
