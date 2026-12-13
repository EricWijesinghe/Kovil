package com.kovil.seller;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.rbac.SellerStaffRole;
import com.kovil.seller.SellerRoutes.Route;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Static guard for the seller API: a customer account becomes a seller only through an approved
 * application (SELLER grant), so no route under /v1/seller/** may be open to any signed-in user
 * unless its service checks seller membership itself.
 */
class SellerRouteAuthorizationTest {

  private static final String AUTHENTICATED = "isAuthenticated()";

  /**
   * Controllers allowed to use isAuthenticated(), and why. Each one resolves the caller's seller
   * membership in its service and answers 403 for a plain customer.
   */
  private static final Map<String, String> SERVICE_CHECKED =
      Map.of(
          // Seller staff hold no SELLER role; SellerStaffService checks membership via
          // SellerAccess.
          "com.kovil.rbac.api.SellerStaffController", "SellerAccess",
          // SolutionIntegrationService calls SellerAccessGuard.requireSeller on every method.
          "com.kovil.solution.api.SolutionIntegrationController", "SellerAccessGuard",
          // QuickReplyService calls SellerAccessGuard (seller:cs:write); chat:* are customer
          // grants.
          "com.kovil.chat.api.QuickReplyController", "SellerAccessGuard",
          // Approved applicants accept the seller terms on first sign-in (prototype s-approved).
          // Added by
          // PR #813; listed ahead so either merge order keeps main green.
          "com.kovil.seller.api.SellerTermsController", "applicant terms consent");

  @Test
  void sellerRoutesAreFound() {
    assertThat(SellerRoutes.all()).hasSizeGreaterThan(30);
  }

  @Test
  void everySellerRouteRequiresAnAuthorityOrAServiceSideSellerCheck() {
    List<String> open =
        SellerRoutes.all().stream()
            .filter(route -> !guarded(route))
            .map(route -> route.describe() + " -> " + route.expression())
            .toList();
    assertThat(open).as("seller routes reachable by any signed-in customer").isEmpty();
  }

  @Test
  void noSellerRouteIsAnonymousOrPermitAll() {
    List<String> anonymous =
        SellerRoutes.all().stream()
            .filter(route -> route.expression() != null)
            .filter(
                route ->
                    route.expression().contains("permitAll")
                        || route.expression().contains("isAnonymous"))
            .map(Route::describe)
            .toList();
    assertThat(anonymous).isEmpty();
  }

  /**
   * S-04: the staff permission each staff-admitting controller must name. Payout-account routes are
   * listed in OWNER_ONLY instead and must admit no staff at all.
   */
  private static final Map<String, String> STAFF_PERMISSION =
      Map.of(
          "SellerOrderController", "seller:orders:write",
          "SellerReturnsController", "seller:orders:write",
          "SellerProductController", "seller:products:write",
          "SellerTranslationController", "seller:products:write",
          "SellerChatController", "seller:cs:write",
          "SellerQnaController", "seller:cs:write",
          "SellerReviewController", "seller:cs:write",
          "SellerSettlementController", "seller:settlement:read",
          "SellerPayoutController", "seller:settlement:read");

  private static final Set<String> OWNER_ONLY = Set.of("/v1/seller/payout-account");

  @Test
  void staffRoutesNameTheirAreasStaffPermission() {
    List<String> wrong =
        SellerRoutes.all().stream()
            .filter(route -> STAFF_PERMISSION.containsKey(route.controller().getSimpleName()))
            .filter(route -> !OWNER_ONLY.contains(route.path()))
            .filter(
                route ->
                    !route
                        .staffPermissions()
                        .equals(Set.of(STAFF_PERMISSION.get(route.controller().getSimpleName()))))
            .map(route -> route.describe() + " -> " + route.staffPermissions())
            .toList();
    assertThat(wrong).isEmpty();
  }

  @Test
  void payoutAccountAdmitsNoStaff() {
    List<Route> account =
        SellerRoutes.all().stream().filter(route -> OWNER_ONLY.contains(route.path())).toList();
    assertThat(account).hasSize(2);
    assertThat(account).allSatisfy(route -> assertThat(route.staffPermissions()).isEmpty());
  }

  @Test
  void staffGuardsNameOnlyGrantableStaffPermissions() {
    Set<String> grantable = SellerStaffRole.REPRESENTATIVE.permissions();
    List<String> unknown =
        SellerRoutes.all().stream()
            .flatMap(route -> route.staffPermissions().stream())
            .filter(permission -> !grantable.contains(permission))
            .toList();
    assertThat(unknown).isEmpty();
  }

  @Test
  void noStaffGuardIsOredWithAnOpenCheck() {
    List<String> open =
        SellerRoutes.all().stream()
            .filter(route -> !route.staffPermissions().isEmpty())
            .filter(route -> route.expression().contains("isAuthenticated"))
            .map(Route::describe)
            .toList();
    assertThat(open).isEmpty();
  }

  private static boolean guarded(Route route) {
    String expression = route.expression();
    if (expression == null) {
      return false;
    }
    if (!route.authorities().isEmpty() || !route.staffPermissions().isEmpty()) {
      return true;
    }
    return AUTHENTICATED.equals(expression.trim())
        && SERVICE_CHECKED.containsKey(route.controller().getName());
  }
}
