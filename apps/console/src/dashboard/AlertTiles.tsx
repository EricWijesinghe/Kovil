import { Link } from "@tanstack/react-router";
import type { AdminDashboard } from "../api/types";
import { t } from "../i18n/useT";
import { Panel } from "../ui/primitives";

type Kpis = AdminDashboard["kpis"];

/** Exception counts (A-14, A-15, A-16) from GET /v1/admin/dashboard. Each tile shows only when its widget is visible to the caller. */
export function AlertTiles({ kpis, chats, claims, invoices }: { kpis: Kpis; chats: boolean; claims: boolean; invoices: boolean }) {
  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-3">
      {chats ? <CountTile label={t("dash.chatsOverdue")} to="/chat/escalations" count={kpis.delayedReplyChats} /> : null}
      {claims ? <CountTile label={t("dash.claimMediation")} to="/chat/escalations" count={kpis.helpRequests} /> : null}
      {invoices ? <CountTile label={t("dash.trackingAnomalies")} to="/orders" count={kpis.trackingAnomalies} /> : null}
    </div>
  );
}

function CountTile({ label, to, count }: { label: string; to: "/chat/escalations" | "/orders"; count: number }) {
  return (
    <Link to={to} className="block">
      <Panel className="flex flex-col gap-4 p-5">
        <p className="min-h-10 text-balance text-sm font-medium text-dim">{label}</p>
        <p className="text-4xl font-semibold tabular-nums tracking-tight">{count.toLocaleString()}</p>
      </Panel>
    </Link>
  );
}
