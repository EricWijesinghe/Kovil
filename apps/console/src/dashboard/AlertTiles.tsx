import { Link } from "@tanstack/react-router";
import type { AdminDashboard } from "../api/types";
import { t } from "../i18n/useT";
import { Panel } from "../ui/primitives";

type Kpis = AdminDashboard["kpis"];
type Visible = { products: boolean; chats: boolean; claims: boolean; invoices: boolean };

/** Prototype a-dash .kgrid: one card per open-work KPI. Each card links to its list; a card shows only when its widget is visible. */
export function AlertTiles({ kpis, visible }: { kpis: Kpis; visible: Visible }) {
  return (
    <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-3 xl:grid-cols-6">
      {visible.products ? (
        <Tile label={t("dash.kpi.productsToday")} to="/review" count={kpis.productsToday}
          sub={t("dash.kpi.productsTodaySub", { touched: kpis.productsTouchedToday, pct: kpis.productsReviewedPct })} />
      ) : null}
      {visible.chats ? (
        <Tile label={t("dash.chatsOverdue")} to="/chat/escalations" count={kpis.delayedReplyChats} sub={t("dash.kpi.chatsOverdueSub")} />
      ) : null}
      {visible.claims ? (
        <Tile label={t("dash.claimMediation")} to="/support" count={kpis.helpRequests} />
      ) : null}
      {visible.invoices ? (
        <Tile label={t("dash.trackingAnomalies")} to="/orders" count={kpis.trackingAnomalies}
          sub={t("dash.kpi.trackingSub", { missing: kpis.trackingMissingEntry, notCollected: kpis.trackingNotCollected, other: kpis.trackingOther })} />
      ) : null}
      <Tile label={t("dash.kpi.reportedPosts")} to="/community" count={kpis.reportedPosts} sub={t("dash.kpi.autoHiddenSub", { count: kpis.autoHiddenPosts })} />
      <Tile label={t("dash.kpi.sellerApplications")} to="/seller-applications" count={kpis.sellerApplications} />
    </div>
  );
}

function Tile({ label, to, count, sub }: { label: string; to: string; count: number; sub?: string }) {
  return (
    <Link to={to} className="block">
      <Panel className="flex h-full flex-col p-4 hover:border-ink">
        <span className="text-[13px] text-dim">{label}</span>
        <b className="mt-1 block text-[28px] leading-[1.2] font-bold tabular-nums">{count.toLocaleString()}</b>
        {sub ? <small className="mt-1 text-xs text-faint">{sub}</small> : null}
      </Panel>
    </Link>
  );
}
