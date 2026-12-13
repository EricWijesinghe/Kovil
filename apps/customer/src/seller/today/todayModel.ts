/** Seller mode home, "오늘 할 일" (prototype s-today-mobile). Pure: no React. */

/** GET /v1/seller/dashboard/summary (backend PR #756): counts only. */
export interface DashboardSummary {
  readonly newOrders: number;
  readonly shipDue: number;
  readonly invoiceMissing: number;
  readonly cancelRequests: number;
  readonly claims: number;
  readonly chatAwaitingReply: number;
}

export type SummaryKey = keyof DashboardSummary;
export type TileTone = "default" | "pink" | "amber";

export interface TodayTile {
  readonly key: SummaryKey;
  readonly tone: TileTone;
  readonly value: number;
  /** Seller route the tile opens. */
  readonly href: string;
}

const KEYS: readonly SummaryKey[] = ["newOrders", "shipDue", "invoiceMissing", "chatAwaitingReply", "claims", "cancelRequests"];

/** Fails closed: any missing or non-integer count makes the whole body invalid. */
export function parseSummary(body: unknown): DashboardSummary | null {
  if (typeof body !== "object" || body === null) return null;
  const record = body as Record<string, unknown>;
  const valid = KEYS.every((k) => Number.isInteger(record[k]) && (record[k] as number) >= 0);
  if (!valid) return null;
  return Object.fromEntries(KEYS.map((k) => [k, record[k]])) as unknown as DashboardSummary;
}

/**
 * Tile order and colour follow the prototype `.kg2` grid (same order as the PC seller center): pink marks what
 * needs a reply or a sale decision, amber a deadline. Each tile opens the list where the work is done.
 */
const TILES: readonly { readonly key: SummaryKey; readonly tone: TileTone; readonly href: string }[] = [
  { key: "newOrders", tone: "pink", href: "/seller/orders" },
  { key: "shipDue", tone: "amber", href: "/seller/orders" },
  { key: "invoiceMissing", tone: "default", href: "/seller/orders" },
  { key: "chatAwaitingReply", tone: "pink", href: "/seller/chat" },
  { key: "claims", tone: "default", href: "/seller/returns" },
  { key: "cancelRequests", tone: "default", href: "/seller/orders/cancel-requests" },
];

export function todayTiles(summary: DashboardSummary): readonly TodayTile[] {
  return TILES.map((tile) => ({ ...tile, value: summary[tile.key] }));
}

/** Zero keeps the tile neutral: the prototype colours only numbers that need action. */
export function effectiveTone(tile: TodayTile): TileTone {
  return tile.value > 0 ? tile.tone : "default";
}

/**
 * Headline count ("23건"). shipDue is every PAID or PREPARING group without tracking, i.e. newOrders plus
 * invoiceMissing (openapi SellerDashboardSummary), so it is not added again.
 */
export function openTaskCount(summary: DashboardSummary): number {
  return summary.newOrders + summary.invoiceMissing + summary.chatAwaitingReply + summary.claims + summary.cancelRequests;
}
