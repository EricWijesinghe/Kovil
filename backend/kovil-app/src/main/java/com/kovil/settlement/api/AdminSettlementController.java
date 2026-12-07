package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.RECONCILE;

import com.kovil.settlement.api.SettlementDtos.ReconciliationReport;
import com.kovil.settlement.internal.ReconciliationService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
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
  private final Clock clock;

  AdminSettlementController(ReconciliationService reconciliation, Clock clock) {
    this.reconciliation = reconciliation;
    this.clock = clock;
  }

  /** Day in Asia/Seoul. Defaults to today when omitted. */
  @GetMapping("/reconciliation")
  @PreAuthorize("hasAuthority('" + RECONCILE + "')")
  public ReconciliationReport reconciliation(
      @RequestParam(value = "date", required = false) LocalDate date) {
    return reconciliation.report(date == null ? LocalDate.now(clock.withZone(KST)) : date);
  }
}
