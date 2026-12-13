import type { AdminDashboard } from "../api/types";

type Kpis = AdminDashboard["kpis"];
export type Visible = { products: boolean; chats: boolean; claims: boolean; invoices: boolean };
/** Prototype `.kc.pk` (#E5226F) and `.kc.am` (#B54708) number accents; plain tiles stay ink. */
export type TileTone = "plain" | "pink" | "amber";

export interface TileSpec {
  readonly id: string;
  readonly labelKey: string;
  readonly to: string;
  readonly count: number;
  readonly tone: TileTone;
  readonly sub?: { readonly key: string; readonly params?: Record<string, number> };
}

/** Prototype a-dash `.kgrid`, in prototype order: 오늘 등록 상품, 기한 초과 채팅, 도움 요청 클레임, 송장 이상, 신고 게시글, 입점 심사. */
export function alertTileSpecs(kpis: Kpis, visible: Visible): TileSpec[] {
  const tiles: (TileSpec | null)[] = [
    visible.products
      ? { id: "products", labelKey: "dash.kpi.productsToday", to: "/products/today", count: kpis.productsToday, tone: "plain",
          sub: { key: "dash.kpi.productsTodaySub", params: { touched: kpis.productsTouchedToday, pct: kpis.productsReviewedPct } } }
      : null,
    visible.chats
      ? { id: "chats", labelKey: "dash.chatsOverdue", to: "/chat/escalations", count: kpis.delayedReplyChats, tone: "pink",
          sub: { key: "dash.kpi.chatsOverdueSub" } }
      : null,
    visible.claims
      ? { id: "claims", labelKey: "dash.claimMediation", to: "/chat/escalations", count: kpis.helpRequests, tone: "pink",
          sub: { key: "dash.kpi.rejectionAppealsSub", params: { count: kpis.rejectionAppeals } } }
      : null,
    visible.invoices
      ? { id: "invoices", labelKey: "dash.trackingAnomalies", to: "/orders", count: kpis.trackingAnomalies, tone: "amber",
          sub: { key: "dash.kpi.trackingSub", params: { missing: kpis.trackingMissingEntry, notCollected: kpis.trackingNotCollected, other: kpis.trackingOther } } }
      : null,
    { id: "posts", labelKey: "dash.kpi.reportedPosts", to: "/community", count: kpis.reportedPosts, tone: "plain",
      sub: { key: "dash.kpi.autoHiddenSub", params: { count: kpis.autoHiddenPosts } } },
    { id: "applications", labelKey: "dash.kpi.sellerApplications", to: "/seller-applications", count: kpis.sellerApplications, tone: "plain" },
  ];
  return tiles.filter((t): t is TileSpec => t !== null);
}
