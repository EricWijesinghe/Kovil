import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createClaimApi, type ReturnClaim } from "../claims/claimApi";
import { LOCALE, t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { createChatEscalationApi, type ChatEscalation } from "./chatEscalationApi";
import { byOldestBreach, hoursSinceDelay } from "./chatEscalationRules";

const client = createApiClient(env, navigator.language);
const chatEscalationApi = createChatEscalationApi(client);
const claimApi = createClaimApi(client);
const ESCALATION_PERMISSION = "chat:escalation:read";
const REFRESH_MS = 60_000;

type Tab = "overdue" | "help" | "all";
const TABS: readonly Tab[] = ["overdue", "help", "all"];

export function ChatEscalationScreen() {
  return <Gate min="STAFF" perm={ESCALATION_PERMISSION}>{() => <ChatEscalationList />}</Gate>;
}

function ChatEscalationList() {
  const [tab, setTab] = useState<Tab>("overdue");
  const overdue = useQuery({
    queryKey: ["chat", "escalations"],
    queryFn: () => chatEscalationApi.list(),
    refetchInterval: REFRESH_MS,
  });
  const help = useQuery({
    queryKey: ["claims", "help"],
    queryFn: () => claimApi.helpClaims(),
    refetchInterval: REFRESH_MS,
  });
  const showOverdue = tab !== "help";
  const showHelp = tab !== "overdue";

  return (
    <>
      <PageTitle>{t("chatDeadline.title")}</PageTitle>
      <Muted>{t("chatDeadline.subtitle")}</Muted>
      <div className="mt-4 flex flex-wrap gap-2" role="tablist">
        {TABS.map((k) => (
          <Button key={k} role="tab" variant={tab === k ? "primary" : "ghost"} aria-selected={tab === k} onClick={() => setTab(k)}>
            {t(`chatDeadline.tab.${k}`)}
          </Button>
        ))}
      </div>
      {showOverdue ? <OverdueList query={overdue} /> : null}
      {showHelp ? <HelpList query={help} /> : null}
    </>
  );
}

function OverdueList({ query }: { query: UseQueryResult<ChatEscalation[], Error> }) {
  if (query.isPending) return <Loading label={t("c.loading")} />;
  if (query.isError) return <Failed message={errorMessage(query.error)} retryLabel={t("c.retry")} onRetry={() => void query.refetch()} />;
  const rows = byOldestBreach(query.data ?? []);
  if (rows.length === 0) return <Muted>{t("chatDeadline.empty")}</Muted>;
  return (
    <ul className="mt-4 flex flex-col gap-2">
      {rows.map((row) => (
        <li key={row.threadId}>
          <EscalationRow row={row} nowMs={query.dataUpdatedAt} />
        </li>
      ))}
    </ul>
  );
}

function EscalationRow({ row, nowMs }: { row: ChatEscalation; nowMs: number }) {
  return (
    <Panel className="flex flex-wrap items-center justify-between gap-2">
      <span className="flex flex-col gap-0.5 text-sm">
        <span className="flex items-center gap-2">
          <Badge label={t("chatDeadline.badge")} tone="danger" />
          <span className="font-medium">{t("chatDeadline.threadRef", { id: row.threadId.slice(0, 8) })}</span>
        </span>
        <span className="text-dim">{t("chatDeadline.parties", { buyerId: row.buyerId, sellerId: row.sellerId })}</span>
        <span className="flex flex-wrap gap-3 pt-1 text-sm">
          <Link to="/chat/escalations/$threadId" params={{ threadId: row.threadId }} className="text-action-text">
            {t("chatDeadline.join")}
          </Link>
          {row.sellerPublicId ? (
            <Link to="/sellers/$id" params={{ id: row.sellerPublicId }} className="text-action-text">
              {t("chatDeadline.callSeller")}
            </Link>
          ) : null}
        </span>
      </span>
      <span className="flex flex-col items-end gap-0.5 text-xs text-dim">
        <span>{t("chatDeadline.waiting", { hours: hoursSinceDelay(row.delayedAt, nowMs) })}</span>
        <span>{t("chatDeadline.delayedAt", { time: formatTime(row.delayedAt) })}</span>
      </span>
    </Panel>
  );
}

function HelpList({ query }: { query: UseQueryResult<ReturnClaim[], Error> }) {
  if (query.isPending) return <Loading label={t("c.loading")} />;
  if (query.isError) return <Failed message={errorMessage(query.error)} retryLabel={t("c.retry")} onRetry={() => void query.refetch()} />;
  const claims = query.data ?? [];
  if (claims.length === 0) return <Muted>{t("chatDeadline.helpEmpty")}</Muted>;
  return (
    <ul className="mt-4 flex flex-col gap-2">
      {claims.map((c) => (
        <li key={c.id}>
          <Panel className="flex flex-wrap items-center justify-between gap-2">
            <span className="flex flex-col gap-0.5 text-sm">
              <span className="flex items-center gap-2">
                <Badge label={t("chatDeadline.helpBadge")} tone="danger" />
                <span className="font-medium">{t("chatDeadline.claimRef", { id: c.id.slice(0, 8) })}</span>
              </span>
              <span className="text-dim">{t(`claim.reason.${c.reasonCode}`)} · {t("chatDeadline.claimParties", { orderId: c.orderId.slice(0, 8), sellerId: c.sellerId })}</span>
            </span>
            <Link to="/claims/$id" params={{ id: c.id }} className="text-sm text-action-text">
              {t("chatDeadline.mediate")}
            </Link>
          </Panel>
        </li>
      ))}
    </ul>
  );
}

const formatTime = (iso: string): string =>
  new Intl.DateTimeFormat(LOCALE, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
