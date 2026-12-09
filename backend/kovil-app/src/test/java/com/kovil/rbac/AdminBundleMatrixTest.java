package com.kovil.rbac;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.shared.security.Role;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Per-role grant matrix read from the migrations (no DB). ADR-056 admin bundles. */
class AdminBundleMatrixTest {

  private static final String FINANCE_ACCESS = "finance:access";

  private final Map<Role, Set<String>> grants = MigrationSeeds.grants();

  /**
   * V10223: FINANCE may also propose and approve payouts and refunds (maker-checker stays
   * server-side).
   */
  @Test
  void financeBundleHoldsFinanceAccessAndSettlementAuthority() {
    assertThat(grants.get(Role.FINANCE))
        .containsExactlyInAnyOrder(
            FINANCE_ACCESS,
            "payout:propose",
            "payout:approve",
            "finance:payment:read",
            "finance:payment:refund",
            "finance:refund:read",
            "finance:settlement:read");
  }

  @Test
  void onlyFinanceAndDeveloperReachFinance() {
    assertThat(grants.get(Role.DEVELOPER)).contains(FINANCE_ACCESS);
    assertThat(grants.get(Role.ADMIN)).doesNotContain(FINANCE_ACCESS);
    assertThat(grants.get(Role.STAFF)).doesNotContain(FINANCE_ACCESS);
    assertThat(grants.get(Role.SELLER)).doesNotContain(FINANCE_ACCESS);
    assertThat(grants.get(Role.CUSTOMER)).doesNotContain(FINANCE_ACCESS);
  }

  @Test
  void financeNeverHoldsCriticalOrSellerGrants() {
    assertThat(grants.get(Role.FINANCE))
        .noneMatch(code -> code.startsWith("seller:") || code.equals("setting:critical:write"));
  }

  @Test
  void generalManagerIsAdminAndKeepsItsOwnGrants() {
    assertThat(grants.get(Role.ADMIN)).contains("product:review", "seller:kyc:review");
    assertThat(grants.get(Role.ADMIN)).doesNotContain("setting:critical:write");
  }
}
