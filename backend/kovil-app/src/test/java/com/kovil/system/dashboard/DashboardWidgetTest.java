package com.kovil.system.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.security.Role;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DashboardWidgetTest {

  @Test
  void developerSeesEveryWidgetAdminSeesOnlyAdminWidgets() {
    assertThat(DashboardWidget.AI_BUDGET.visibleTo(Set.of(Role.DEVELOPER))).isTrue();
    assertThat(DashboardWidget.AI_BUDGET.visibleTo(Set.of(Role.ADMIN))).isFalse();
    assertThat(DashboardWidget.ORDERS_TODAY.visibleTo(Set.of(Role.ADMIN))).isTrue();
    assertThat(DashboardWidget.ORDERS_TODAY.visibleTo(Set.of(Role.CUSTOMER))).isFalse();
  }

  @Test
  void financeWidgetIsScopedToFinanceAndAbove() {
    assertThat(DashboardWidget.FINANCE_REFUNDS.visibleTo(Set.of(Role.FINANCE))).isTrue();
    assertThat(DashboardWidget.FINANCE_REFUNDS.visibleTo(Set.of(Role.DEVELOPER))).isTrue();
    assertThat(DashboardWidget.FINANCE_REFUNDS.visibleTo(Set.of(Role.STAFF))).isFalse();
    assertThat(DashboardWidget.FINANCE_REFUNDS.visibleTo(Set.of(Role.CUSTOMER))).isFalse();
    assertThat(DashboardWidget.ORDERS_TODAY.visibleTo(Set.of(Role.FINANCE))).isFalse();
  }

  @Test
  void opsWidgetsAreVisibleToAdminsOnly() {
    assertThat(DashboardWidget.PRODUCTS_TODAY.visibleTo(Set.of(Role.ADMIN))).isTrue();
    assertThat(DashboardWidget.CHATS_OVERDUE.visibleTo(Set.of(Role.STAFF))).isFalse();
    assertThat(DashboardWidget.CLAIMS_MEDIATION.visibleTo(Set.of(Role.CUSTOMER))).isFalse();
    assertThat(DashboardWidget.TRACKING_ANOMALIES.capabilityKey())
        .isEqualTo("dashboard.widget.tracking.anomalies");
  }

  @Test
  void validatedOrderDropsDuplicatesAndRejectsUnknownIds() {
    assertThat(DashboardWidget.validatedOrder(List.of("ai.budget", "orders.today", "ai.budget")))
        .containsExactly("ai.budget", "orders.today");
    assertThatThrownBy(() -> DashboardWidget.validatedOrder(List.of("made.up")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void capabilityKeysMatchTheConsoleRegistry() {
    assertThat(DashboardWidget.FRAUD_QUEUE.capabilityKey())
        .isEqualTo("dashboard.widget.fraud.queue");
  }
}
