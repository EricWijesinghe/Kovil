import { describe, expect, it } from "vitest";
import { WIDGET_REGISTRY, resolveLayout, visibleWidgets } from "./widgetRegistry";

const ALL = new Set(WIDGET_REGISTRY.map((w) => w.capability));
const ids = (ws: { id: string }[]) => ws.map((w) => w.id);

describe("visibleWidgets", () => {
  it("returns only widgets whose capability the caller holds", () => {
    const caps = new Set(["dashboard.widget.orders.today"]);
    expect(ids(visibleWidgets(caps))).toEqual(["orders.today"]);
  });

  it("returns nothing with no capabilities", () => {
    expect(visibleWidgets(new Set())).toEqual([]);
  });
});

describe("resolveLayout", () => {
  it("keeps the saved order for visible widgets", () => {
    const saved = { widgetIds: ["fraud.queue", "orders.today"] };
    expect(ids(resolveLayout(saved, ALL))).toEqual(["fraud.queue", "orders.today", "payouts.due", "ai.budget", "app.versions", "system.health", "finance.refunds", "products.today", "tracking.anomalies", "chats.overdue", "claims.mediation"]);
  });

  it("drops saved widgets the caller can no longer see", () => {
    const caps = new Set(["dashboard.widget.orders.today"]);
    expect(ids(resolveLayout({ widgetIds: ["fraud.queue", "orders.today"] }, caps))).toEqual(["orders.today"]);
  });

  it("drops unknown and duplicate ids", () => {
    const saved = { widgetIds: ["ghost", "orders.today", "orders.today"] };
    expect(ids(resolveLayout(saved, ALL)).slice(0, 2)).toEqual(["orders.today", "payouts.due"]);
  });

  it("falls back to default order when no layout is saved", () => {
    expect(ids(resolveLayout(null, ALL))[0]).toBe("orders.today");
    expect(ids(resolveLayout(undefined, ALL))).toHaveLength(WIDGET_REGISTRY.length);
  });
});
