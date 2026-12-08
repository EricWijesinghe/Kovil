import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { createReturnsApi, RETURN_KINDS, RETURN_STATUSES, type ReturnView } from "../api/returns";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { pickupLabel, refundKrw, timelineFor, toReturnFilter } from "../returns/returnRules";
import { Gate } from "../ui/Gate";
import { Badge, Failed, Loading, Muted, PageTitle, Panel, EmptyState } from "../ui/primitives";

const returnsApi = createReturnsApi(createApiClient(env, navigator.language));

export function ReturnsScreen() {
  return <Gate min="STAFF">{() => <ReturnsView />}</Gate>;
}

function ReturnsView() {
  const [status, setStatus] = useState("");
  const [kind, setKind] = useState("");
  const [selected, setSelected] = useState<string>();
  const filter = toReturnFilter(status, kind);
  const list = useQuery({ queryKey: ["returns", filter], queryFn: () => returnsApi.list(filter) });

  return (
    <>
      <PageTitle>{t("ret.title")}</PageTitle>
      <div className="mb-4 flex flex-wrap gap-3">
        <label className="flex flex-col text-sm">
          {t("ret.filterStatus")}
          <select aria-label={t("ret.filterStatus")} value={status} onChange={(e) => setStatus(e.target.value)} className="rounded bg-black/[0.05] p-2">
            <option value="">{t("ret.all")}</option>
            {RETURN_STATUSES.map((s) => <option key={s} value={s}>{t(`ret.status.${s}`)}</option>)}
          </select>
        </label>
        <label className="flex flex-col text-sm">
          {t("ret.filterKind")}
          <select aria-label={t("ret.filterKind")} value={kind} onChange={(e) => setKind(e.target.value)} className="rounded bg-black/[0.05] p-2">
            <option value="">{t("ret.all")}</option>
            {RETURN_KINDS.map((k) => <option key={k} value={k}>{t(`ret.kind.${k}`)}</option>)}
          </select>
        </label>
      </div>
      {list.isPending ? <Loading label={t("c.loading")} /> : null}
      {list.isError ? <Failed message={errorMessage(list.error)} retryLabel={t("c.retry")} onRetry={() => void list.refetch()} /> : null}
      {list.data?.length === 0 ? <EmptyState label={t("ret.empty")} /> : null}
      <div className="grid gap-4 md:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
        <ul className="flex flex-col gap-2">
          {(list.data ?? []).map((r) => (
            <li key={r.id}>
              <button type="button" aria-pressed={r.id === selected} onClick={() => setSelected(r.id)} className="w-full text-start">
                <Panel className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-sm tabular-nums">{r.id.slice(0, 8)} · {t(`ret.reason.${r.reasonCode}`)}</span>
                  <span className="flex gap-2"><Badge label={t(`ret.kind.${r.kind}`)} /><Badge label={t(`ret.status.${r.status}`)} /></span>
                </Panel>
              </button>
            </li>
          ))}
        </ul>
        {selected ? <ReturnDetail id={selected} /> : <Muted>{t("ret.pickOne")}</Muted>}
      </div>
    </>
  );
}

function ReturnDetail({ id }: { id: string }) {
  const q = useQuery({ queryKey: ["return", id], queryFn: () => returnsApi.detail(id) });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  return <DetailBody view={q.data} />;
}

function DetailBody({ view }: { view: ReturnView }) {
  const refund = refundKrw(view);
  const pickup = pickupLabel(view);
  return (
    <Panel className="flex flex-col gap-3 text-sm">
      <h2 className="text-lg font-medium">{t("ret.detail")}</h2>
      <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 tabular-nums">
        <dt>{t("ret.requestedAt")}</dt><dd>{new Date(view.requestedAt).toLocaleString()}</dd>
        <dt>{t("ret.items")}</dt><dd>{t("ret.lineQty", { line: view.orderLineId.slice(0, 8), qty: view.qty })}</dd>
        <dt>{t("ret.reasonLabel")}</dt><dd>{t(`ret.reason.${view.reasonCode}`)}</dd>
        <dt>{t("ret.refund")}</dt><dd>{refund === undefined ? t("ret.noRefund") : formatKrw(refund)}</dd>
        {pickup ? <><dt>{t("ret.pickup")}</dt><dd>{pickup}</dd></> : null}
      </dl>
      <ol aria-label={t("ret.timeline")} className="flex flex-col gap-1">
        {timelineFor(view.status).map((s) => (
          <li key={s.status} data-state={s.state} className={s.state === "pending" ? "text-faint" : ""}>
            {t(`ret.status.${s.status}`)}{s.state === "current" || s.state === "terminal" ? ` · ${t("ret.now")}` : ""}
          </li>
        ))}
      </ol>
    </Panel>
  );
}
