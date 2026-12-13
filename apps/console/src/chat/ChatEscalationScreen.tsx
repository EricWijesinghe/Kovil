import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createClaimApi, type ReturnClaim } from "../claims/claimApi";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Failed, Loading, Muted, PageTitle, TabBar } from "../ui/primitives";
import { HelpTable, OverdueTable } from "./EscalationTables";
import { createChatEscalationApi, type ChatEscalation } from "./chatEscalationApi";
import { byOldestBreach } from "./chatEscalationRules";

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

/** Tab label with its live count; the count shows a dash until the list has loaded. */
const countOf = <T,>(query: UseQueryResult<T[], Error>): string => (query.data ? String(query.data.length) : "—");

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
  const items = TABS.map((k) => ({ key: k, text: tabText(k, overdue, help) }));
  const showOverdue = tab !== "help";
  const showHelp = tab !== "overdue";

  return (
    <>
      <PageTitle>{t("chatDeadline.title")}</PageTitle>
      <Muted>{t("chatDeadline.subtitle")}</Muted>
      <div className="mt-4">
        <TabBar label={t("chatDeadline.title")} value={tab} onChange={setTab} items={items} />
      </div>
      {showOverdue ? <OverdueSection query={overdue} /> : null}
      {showHelp ? <HelpSection query={help} /> : null}
    </>
  );
}

function tabText(tab: Tab, overdue: UseQueryResult<ChatEscalation[], Error>, help: UseQueryResult<ReturnClaim[], Error>): string {
  if (tab === "overdue") return `${t("chatDeadline.tab.overdue")} ${countOf(overdue)}`;
  if (tab === "help") return `${t("chatDeadline.tab.help")} ${countOf(help)}`;
  return t("chatDeadline.tab.all");
}

function OverdueSection({ query }: { query: UseQueryResult<ChatEscalation[], Error> }) {
  if (query.isPending) return <Loading label={t("c.loading")} />;
  if (query.isError) return <Failed message={errorMessage(query.error)} retryLabel={t("c.retry")} onRetry={() => void query.refetch()} />;
  const rows = byOldestBreach(query.data ?? []);
  if (rows.length === 0) return <Muted>{t("chatDeadline.empty")}</Muted>;
  return (
    <section className="flex flex-col gap-3">
      <OverdueTable rows={rows} nowMs={query.dataUpdatedAt} />
      <Muted>{t("chatDeadline.footnote")}</Muted>
    </section>
  );
}

function HelpSection({ query }: { query: UseQueryResult<ReturnClaim[], Error> }) {
  if (query.isPending) return <Loading label={t("c.loading")} />;
  if (query.isError) return <Failed message={errorMessage(query.error)} retryLabel={t("c.retry")} onRetry={() => void query.refetch()} />;
  const claims = query.data ?? [];
  if (claims.length === 0) return <Muted>{t("chatDeadline.helpEmpty")}</Muted>;
  return <HelpTable claims={claims} />;
}
