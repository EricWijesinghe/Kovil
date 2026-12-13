/** Seller mode home, "오늘 할 일" (prototype s-today-mobile). Pure: no React. */

/** GET /v1/seller/dashboard/summary (backend PR #756): counts only. */
export interface DashboardSummary {
  readonly newOrders: number;
  readonly shipDue: number;
  readonly invoiceMissing: number;
  readonly cancelRequests: number;
  readonly claims: number;
  readonly chatAwaitingReply: number;
  /** Products an admin took down (TAKEN_DOWN); added by backend PR #860, read as 0 from older servers. */
  readonly deletedProducts: number;
}

export type SummaryKey = keyof DashboardSummary;
export type TileTone = "default" | "pink" | "amber" | "red";

export interface TodayTile {
  readonly key: SummaryKey;
  readonly tone: TileTone;
  readonly value: number;
  /** Seller route the tile opens. */
  readonly href: string;
}

const KEYS: readonly SummaryKey[] = [
  "newOrders",
  "shipDue",
  "invoiceMissing",
  "chatAwaitingReply",
  "claims",
  "cancelRequests",
  "deletedProducts",
];
/** Counts a server may not send yet; absent means zero, present but invalid still fails closed. */
const OPTIONAL_KEYS: ReadonlySet<SummaryKey> = new Set(["deletedProducts"]);

const isCount = (value: unknown): boolean => Number.isInteger(value) && (value as number) >= 0;

/** Fails closed: any missing or non-integer required count makes the whole body invalid. */
export function parseSummary(body: unknown): DashboardSummary | null {
  if (typeof body !== "object" || body === null) return null;
  const record = body as Record<string, unknown>;
  const read = (k: SummaryKey): unknown => (record[k] === undefined && OPTIONAL_KEYS.has(k) ? 0 : record[k]);
  if (!KEYS.every((k) => isCount(read(k)))) return null;
  return Object.fromEntries(KEYS.map((k) => [k, read(k)])) as unknown as DashboardSummary;
}

type TileSpec = { readonly key: SummaryKey; readonly tone: TileTone; readonly href: string };

/**
 * Tile order and colour follow the prototype s-today-mobile `.kg2` grid: pink marks what needs a reply or a sale
 * decision, amber a deadline, red a product an admin took down. Each tile opens the list where the work is done.
 */
const TILES: readonly TileSpec[] = [
  { key: "newOrders", tone: "pink", href: "/seller/orders" },
  { key: "shipDue", tone: "amber", href: "/seller/orders" },
  { key: "invoiceMissing", tone: "default", href: "/seller/orders" },
  { key: "chatAwaitingReply", tone: "pink", href: "/seller/chat" },
  { key: "claims", tone: "default", href: "/seller/returns" },
  { key: "deletedProducts", tone: "red", href: "/seller/products?tab=DELETED" },
];
/** Not one of the prototype's six cards, so it only appears while a buyer is waiting on a cancel decision. */
const CANCEL_TILE: TileSpec = { key: "cancelRequests", tone: "pink", href: "/seller/orders/cancel-requests" };

export function todayTiles(summary: DashboardSummary): readonly TodayTile[] {
  const specs = summary.cancelRequests > 0 ? [...TILES, CANCEL_TILE] : TILES;
  return specs.map((tile) => ({ ...tile, value: summary[tile.key] }));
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
  return (
    summary.newOrders +
    summary.invoiceMissing +
    summary.chatAwaitingReply +
    summary.claims +
    summary.cancelRequests +
    summary.deletedProducts
  );
}
