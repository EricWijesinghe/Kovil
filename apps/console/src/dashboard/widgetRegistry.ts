// Dashboard widget registry. Visibility comes only from the server capability set (GET /v1/me/capabilities), never from role names.
export interface WidgetSpec {
  readonly id: string;
  readonly titleKey: string;
  /** Capability key the caller must hold for the widget to appear. */
  readonly capability: string;
  readonly defaultOrder: number;
}

export const WIDGET_REGISTRY: readonly WidgetSpec[] = [
  { id: "orders.today", titleKey: "dash.ordersToday", capability: "dashboard.widget.orders.today", defaultOrder: 0 },
  { id: "payouts.due", titleKey: "dash.payoutsDue", capability: "dashboard.widget.payouts.due", defaultOrder: 1 },
  { id: "ai.budget", titleKey: "dash.aiBudget", capability: "dashboard.widget.ai.budget", defaultOrder: 2 },
  { id: "fraud.queue", titleKey: "dash.fraudQueue", capability: "dashboard.widget.fraud.queue", defaultOrder: 3 },
  { id: "app.versions", titleKey: "dash.appVersions", capability: "dashboard.widget.app.versions", defaultOrder: 4 },
  { id: "system.health", titleKey: "dash.systemHealth", capability: "dashboard.widget.system.health", defaultOrder: 5 },
  { id: "finance.refunds", titleKey: "dash.financeRefunds", capability: "dashboard.widget.finance.refunds", defaultOrder: 6 },
  { id: "products.today", titleKey: "dash.productsToday", capability: "dashboard.widget.products.today", defaultOrder: 7 },
  { id: "tracking.anomalies", titleKey: "dash.trackingAnomalies", capability: "dashboard.widget.tracking.anomalies", defaultOrder: 8 },
  { id: "chats.overdue", titleKey: "dash.chatsOverdue", capability: "dashboard.widget.chats.overdue", defaultOrder: 9 },
  { id: "claims.mediation", titleKey: "dash.claimMediation", capability: "dashboard.widget.claims.mediation", defaultOrder: 10 },
];

/** Widgets the caller may see, in registry default order. */
export function visibleWidgets(capabilities: ReadonlySet<string>, registry: readonly WidgetSpec[] = WIDGET_REGISTRY): WidgetSpec[] {
  return registry.filter((w) => capabilities.has(w.capability)).sort((a, b) => a.defaultOrder - b.defaultOrder);
}

export interface SavedLayout {
  readonly widgetIds: readonly string[];
}

/**
 * Applies a saved per-user layout. Drops ids that are unknown or no longer visible,
 * keeps the saved order, and appends newly visible widgets at the end.
 */
export function resolveLayout(
  saved: SavedLayout | null | undefined,
  capabilities: ReadonlySet<string>,
  registry: readonly WidgetSpec[] = WIDGET_REGISTRY,
): WidgetSpec[] {
  const visible = visibleWidgets(capabilities, registry);
  const byId = new Map(visible.map((w) => [w.id, w]));
  const ordered: WidgetSpec[] = [];
  const seen = new Set<string>();
  for (const id of saved?.widgetIds ?? []) {
    const w = byId.get(id);
    if (w && !seen.has(id)) {
      ordered.push(w);
      seen.add(id);
    }
  }
  return [...ordered, ...visible.filter((w) => !seen.has(w.id))];
}
