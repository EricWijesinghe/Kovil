import { describe, expect, it } from "vitest";
import type { SellerOrder } from "./api";
import { filterOrders, formatDeadline, parseOrderTab } from "./orders";

const NOW = Date.parse("2026-12-09T09:00:00Z");
const DAY = 24 * 60 * 60 * 1000;

const order = (id: string, status: SellerOrder["status"], paidDaysAgo: number | null, title = "Linen shirt"): SellerOrder => ({
  id,
  orderNo: `KV-${id}`,
  status,
  subtotalKrw: 1000,
  items: [{ id: `${id}-1`, productTitle: title, size: "M", color: "Navy", qty: 1, lineTotalKrw: 1000 }],
  shipment: null,
  paidAt: paidDaysAgo === null ? null : new Date(NOW - paidDaysAgo * DAY).toISOString(),
  shipDeadlineAt: null,
});

const orders = [
  order("a", "PAID", 1),
  order("b", "PREPARING", 2, "Wool coat"),
  order("c", "SHIPPED", 10),
  order("d", "CANCELLED", null),
];

const base = { tab: "all" as const, query: "", recentOnly: false };

describe("filterOrders", () => {
  it("returns every order on the all tab", () => {
    expect(filterOrders(orders, base, NOW).map((o) => o.id)).toEqual(["a", "b", "c", "d"]);
  });

  it("filters by status tab", () => {
    expect(filterOrders(orders, { ...base, tab: "new" }, NOW).map((o) => o.id)).toEqual(["a"]);
    expect(filterOrders(orders, { ...base, tab: "shipped" }, NOW).map((o) => o.id)).toEqual(["c"]);
    expect(filterOrders(orders, { ...base, tab: "cancelled" }, NOW).map((o) => o.id)).toEqual(["d"]);
  });

  it("matches the query against order number and product name, ignoring case and spaces", () => {
    expect(filterOrders(orders, { ...base, query: " wool " }, NOW).map((o) => o.id)).toEqual(["b"]);
    expect(filterOrders(orders, { ...base, query: "KV-c" }, NOW).map((o) => o.id)).toEqual(["c"]);
  });

  it("keeps only orders paid in the last 7 days when the recent filter is on", () => {
    expect(filterOrders(orders, { ...base, recentOnly: true }, NOW).map((o) => o.id)).toEqual(["a", "b"]);
  });
});

describe("formatDeadline", () => {
  it("shows the deadline in Seoul time", () => {
    expect(formatDeadline("2026-12-10T09:00:00Z", "ko")).toContain("18");
    expect(formatDeadline("2026-12-10T09:00:00Z", "en")).toContain("18:00");
  });
});

describe("parseOrderTab", () => {
  it("accepts known tabs and falls back to new orders", () => {
    expect(parseOrderTab("preparing")).toBe("preparing");
    expect(parseOrderTab("bogus")).toBe("new");
    expect(parseOrderTab(undefined)).toBe("new");
  });
});
