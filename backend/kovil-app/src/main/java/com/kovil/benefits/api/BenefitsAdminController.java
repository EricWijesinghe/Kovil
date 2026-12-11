package com.kovil.benefits.api;

import static com.kovil.settlement.api.SettlementPermissions.FINANCE_SETTLEMENT_READ;

import com.kovil.benefits.internal.BenefitsSummaryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Staff read of the benefits policy summary (coupon and points cost, translation cost). */
@RestController
@RequestMapping("/v1/admin/benefits")
class BenefitsAdminController {

  private static final String READ = "hasAuthority('" + FINANCE_SETTLEMENT_READ + "')";

  private final BenefitsSummaryService summary;

  BenefitsAdminController(BenefitsSummaryService summary) {
    this.summary = summary;
  }

  @GetMapping("/summary")
  @PreAuthorize(READ)
  BenefitsSummary summary() {
    return summary.thisMonth();
  }
}
