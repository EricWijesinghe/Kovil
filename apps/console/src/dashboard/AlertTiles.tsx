import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { api } from "../api/instance";
import { createApiClient } from "../api/client";
import { env } from "../api/instance";
import { createChatEscalationApi } from "../chat/chatEscalationApi";
import { createClaimApi } from "../claims/claimApi";
import { t } from "../i18n/useT";
import { Panel } from "../ui/primitives";

const client = createApiClient(env, navigator.language);
const chatApi = createChatEscalationApi(client);
const claimApi = createClaimApi(client);
const REFRESH_MS = 60_000;

/** Exception counts (A-15, A-16, A-14). Each tile shows only when its widget is visible to the caller. */
export function AlertTiles({ chats, claims, invoices }: { chats: boolean; claims: boolean; invoices: boolean }) {
  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-3">
      {chats ? <CountTile label={t("dash.chatsOverdue")} to="/chat/escalations" query="chats" /> : null}
      {claims ? <CountTile label={t("dash.claimMediation")} to="/chat/escalations" query="claims" /> : null}
      {invoices ? <CountTile label={t("dash.trackingAnomalies")} to="/orders" query="invoices" /> : null}
    </div>
  );
}

function CountTile({ label, to, query }: { label: string; to: "/chat/escalations" | "/orders"; query: "chats" | "claims" | "invoices" }) {
  const count = useCount(query);
  return (
    <Link to={to} className="block">
      <Panel className="flex flex-col gap-4 p-5">
        <p className="min-h-10 text-balance text-sm font-medium text-dim">{label}</p>
        <p className="text-4xl font-semibold tabular-nums tracking-tight">{count === undefined ? "–" : count.toLocaleString()}</p>
      </Panel>
    </Link>
  );
}

function useCount(kind: "chats" | "claims" | "invoices"): number | undefined {
  const chats = useQuery({ queryKey: ["chat", "escalations"], queryFn: () => chatApi.list(), refetchInterval: REFRESH_MS, enabled: kind === "chats" });
  const claims = useQuery({ queryKey: ["claims", "help"], queryFn: () => claimApi.helpClaims(), refetchInterval: REFRESH_MS, enabled: kind === "claims" });
  const invoices = useQuery({ queryKey: ["order-anomalies", undefined], queryFn: () => api.anomalies(), refetchInterval: REFRESH_MS, enabled: kind === "invoices" });
  if (kind === "chats") return chats.data?.length;
  if (kind === "claims") return claims.data?.length;
  return invoices.data?.length;
}
