import type { KpiSummary } from "../api/types";

export type KpiRoute = "/review" | "/seller-applications" | "/sellers" | "/orders" | "/users";

/** One dashboard tile: a count or amount that opens the list behind it. */
export interface KpiTile {
  id: string;
  labelKey: string;
  value: number;
  to: KpiRoute;
  format: "count" | "krw";
  tone?: "success" | "trust";
}

/** Exception tiles: work waiting on staff. Each opens its review list. */
export function exceptionTiles(k: KpiSummary): KpiTile[] {
  return [
    { id: "pendingProducts", labelKey: "o.pendingProducts", value: k.pendingProducts, to: "/review", format: "count" },
    { id: "pendingSellers", labelKey: "o.pendingSellers", value: k.pendingSellers, to: "/seller-applications", format: "count", tone: "trust" },
  ];
}

/** Headline tiles: live catalogue and users, plus today's money and signups. */
export function headlineTiles(k: KpiSummary): KpiTile[] {
  return [
    { id: "liveProducts", labelKey: "o.liveProducts", value: k.liveProducts, to: "/sellers", format: "count", tone: "success" },
    { id: "activeUsers", labelKey: "o.totalUsers", value: k.activeUsers, to: "/users", format: "count", tone: "success" },
    { id: "paidGmvToday", labelKey: "o.paidGmvToday", value: k.paidGmvTodayKrw, to: "/orders", format: "krw" },
    { id: "newSignupsToday", labelKey: "o.newSignupsToday", value: k.newSignupsToday, to: "/users", format: "count" },
  ];
}
