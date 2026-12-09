package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.FINANCE_SETTLEMENT_READ;
import static com.kovil.settlement.api.SettlementPermissions.PAYOUT_PROPOSE;
import static com.kovil.settlement.api.SettlementPermissions.RECONCILE;

import com.kovil.settlement.api.SettlementDtos.ReconciliationReport;
import com.kovil.settlement.api.SettlementDtos.SellerWeeklyStatement;
import com.kovil.settlement.api.SettlementDtos.WeeklyStatement;
import com.kovil.settlement.internal.ReconciliationService;
import com.kovil.settlement.internal.SellerStatementService;
import com.kovil.settlement.internal.WeeklyStatementService;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/settlement")
public class AdminSettlementController {

  private static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private final ReconciliationService reconciliation;
  private final WeeklyStatementService weekly;
  private final SellerStatementService statements;
  private final Clock clock;

  AdminSettlementController(
      ReconciliationService reconciliation,
      WeeklyStatementService weekly,
      SellerStatementService statements,
      Clock clock) {
    this.reconciliation = reconciliation;
    this.weekly = weekly;
    this.statements = statements;
    this.clock = clock;
  }

  /** Day in Asia/Seoul. Defaults to today when omitted. */
  @GetMapping("/reconciliation")
  @PreAuthorize("hasAuthority('" + RECONCILE + "')")
  public ReconciliationReport reconciliation(
      @RequestParam(value = "date", required = false) LocalDate date) {
    return reconciliation.report(date == null ? LocalDate.now(clock.withZone(KST)) : date);
  }

  /** Seller statements of the week containing {@code date}; creates any that are missing. */
  @PostMapping("/weekly/statements")
  @PreAuthorize("hasAuthority('" + PAYOUT_PROPOSE + "')")
  public List<SellerWeeklyStatement> issueStatements(
      @RequestParam(value = "date", required = false) LocalDate date) {
    return statements.issue(date == null ? LocalDate.now(clock.withZone(KST)) : date);
  }

  @GetMapping("/weekly/statements")
  @PreAuthorize("hasAuthority('" + FINANCE_SETTLEMENT_READ + "')")
  public List<SellerWeeklyStatement> statements(
      @RequestParam(value = "date", required = false) LocalDate date) {
    return statements.statements(date == null ? LocalDate.now(clock.withZone(KST)) : date);
  }

  /** Proposes the payout of one statement; it then needs the usual payout approval. */
  @PostMapping("/weekly/statements/{id}/payout")
  @PreAuthorize("hasAuthority('" + PAYOUT_PROPOSE + "')")
  public SellerWeeklyStatement requestPayout(Authentication authentication, @PathVariable UUID id) {
    return statements.requestPayout(Actor.from(authentication), id);
  }

  /** Weekly statement (Monday to Monday, Asia/Seoul) containing {@code date}; default this week. */
  @GetMapping("/weekly")
  @PreAuthorize("hasAuthority('" + FINANCE_SETTLEMENT_READ + "')")
  public WeeklyStatement weekly(@RequestParam(value = "date", required = false) LocalDate date) {
    return weekly.weekOf(date == null ? LocalDate.now(clock.withZone(KST)) : date);
  }
}
