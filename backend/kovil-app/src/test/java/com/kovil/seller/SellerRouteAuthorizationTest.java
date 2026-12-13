package com.kovil.seller;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.seller.SellerRoutes.Route;
import java.util.List;
import java.util.Map;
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

  private static boolean guarded(Route route) {
    String expression = route.expression();
    if (expression == null) {
      return false;
    }
    if (!route.authorities().isEmpty()) {
      return true;
    }
    return AUTHENTICATED.equals(expression.trim())
        && SERVICE_CHECKED.containsKey(route.controller().getName());
  }
}
