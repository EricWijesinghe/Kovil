import type { UseQueryResult } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Failed, Loading, Muted, Panel } from "../ui/primitives";
import type { ReturnClaim } from "./claimApi";

/** Left pane (A-16): help-request claims. The 기한 초과 tab links back to the escalation list. */
export function ClaimQueue({ query, selectedId }: { query: UseQueryResult<ReturnClaim[], Error>; selectedId: string }) {
  return (
    <Panel className="flex flex-col gap-3 p-3">
      <h2 className="px-1 text-sm font-semibold">{t("claim.queue.title")}</h2>
      <nav className="flex gap-1 border-b border-[#e5e5e5] text-sm">
        <Link to="/chat/escalations" className="-mb-px border-b-2 border-transparent px-2.5 py-2 text-[#777777]">
          {t("claim.queue.overdue")}
        </Link>
        <span className="-mb-px border-b-2 border-ink px-2.5 py-2 font-bold text-ink" aria-current="page">
          {t("claim.queue.help")}{query.data ? ` ${query.data.length}` : ""}
        </span>
      </nav>
      <QueueBody query={query} selectedId={selectedId} />
    </Panel>
  );
}

function QueueBody({ query, selectedId }: { query: UseQueryResult<ReturnClaim[], Error>; selectedId: string }) {
  if (query.isPending) return <Loading label={t("c.loading")} />;
  if (query.isError) return <Failed message={errorMessage(query.error)} retryLabel={t("c.retry")} onRetry={() => void query.refetch()} />;
  const claims = query.data ?? [];
  if (claims.length === 0) return <Muted>{t("chatDeadline.helpEmpty")}</Muted>;
  return (
    <ul className="flex flex-col gap-1">
      {claims.map((c) => {
        const selected = c.id === selectedId;
        return (
          <li key={c.id}>
            <Link
              to="/claims/$id"
              params={{ id: c.id }}
              aria-current={selected ? "true" : undefined}
              className={`flex flex-col gap-0.5 rounded-md px-2.5 py-2 text-sm ${selected ? "bg-black/[0.06]" : "hover:bg-black/[0.03]"}`}
            >
              <span className="font-medium tabular-nums">{t("chatDeadline.claimParties", { orderId: c.orderId.slice(0, 8), sellerId: c.sellerId })}</span>
              <span className="text-xs text-dim">{t(`claim.kind.${c.kind}`)} · {t(`claim.reason.${c.reasonCode}`)}</span>
            </Link>
          </li>
        );
      })}
    </ul>
  );
}
