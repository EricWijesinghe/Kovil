import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Failed, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { createSupportApi, type QueueFilter, type SupportStatus } from "./supportApi";
import { SupportTicketPanel } from "./SupportTicketPanel";
import { slaState, type SlaState } from "./supportRules";

const supportApi = createSupportApi(createApiClient(env, navigator.language));
const STATUSES: SupportStatus[] = ["OPEN", "IN_PROGRESS", "WAITING_CUSTOMER", "RESOLVED", "CLOSED"];

export function SupportQueueScreen() {
  return <Gate min="STAFF">{() => <SupportQueueView />}</Gate>;
}

function SupportQueueView() {
  const [status, setStatus] = useState<SupportStatus | "">("");
  const [mine, setMine] = useState(false);
  const [selected, setSelected] = useState<string>();
  const filter: QueueFilter = { status: status || undefined, mine };
  const queue = useQuery({ queryKey: ["support", "queue", filter], queryFn: () => supportApi.queue(filter) });

  return (
    <>
      <PageTitle>{t("support.queue.title")}</PageTitle>
      <div className="mb-4 flex flex-wrap items-end gap-3">
        <label className="flex flex-col text-sm">
          {t("support.queue.filterStatus")}
          <select aria-label={t("support.queue.filterStatus")} value={status} onChange={(e) => setStatus(e.target.value as SupportStatus | "")} className="rounded bg-black/[0.05] p-2">
            <option value="">{t("support.queue.all")}</option>
            {STATUSES.map((s) => <option key={s} value={s}>{t(`support.status.${s}`)}</option>)}
          </select>
        </label>
        <label className="flex items-center gap-2 text-sm">
          <input type="checkbox" checked={mine} onChange={(e) => setMine(e.target.checked)} />
          {t("support.queue.mineOnly")}
        </label>
      </div>
      {queue.isPending ? <Loading label={t("c.loading")} /> : null}
      {queue.isError ? <Failed message={errorMessage(queue.error)} retryLabel={t("c.retry")} onRetry={() => void queue.refetch()} /> : null}
      {queue.data?.length === 0 ? <Muted>{t("support.queue.empty")}</Muted> : null}
      <div className="grid gap-4 md:grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)]">
        <ul className="flex flex-col gap-2">
          {(queue.data ?? []).map(({ ticket, overdue }) => {
            const sla = slaState(ticket.firstResponseDueAt, ticket.firstRespondedAt, ticket.status, Date.now());
            return (
              <li key={ticket.id}>
                <button type="button" aria-pressed={ticket.id === selected} onClick={() => setSelected(ticket.id)} className="w-full text-start">
                  <Panel className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-sm">{ticket.subject}</span>
                    <span className="flex gap-2">
                      {overdue && <Badge label={t("support.queue.overdue")} tone={slaTone("breached")} />}
                      <Badge label={t(`support.queue.sla.${sla}`)} tone={slaTone(sla)} />
                      <Badge label={t(`support.status.${ticket.status}`)} />
                    </span>
                  </Panel>
                </button>
              </li>
            );
          })}
        </ul>
        {selected ? <SupportTicketPanel ticketId={selected} api={supportApi} /> : <Muted>{t("support.queue.pick")}</Muted>}
      </div>
    </>
  );
}

function slaTone(state: SlaState): "neutral" | "saffron" | "urgency" | "success" {
  if (state === "breached") return "urgency";
  if (state === "atRisk") return "saffron";
  if (state === "ok") return "success";
  return "neutral";
}
