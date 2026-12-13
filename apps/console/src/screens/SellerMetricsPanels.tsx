import { useState, type ReactNode } from "react";
import type { UseQueryResult } from "@tanstack/react-query";
import { splitContact, formatPercent, soldOutOverLimit } from "../ops/sellerMetrics";
import type { SellerQualityMetrics, SellerWarning } from "../api/ops";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Button, Failed, Loading, Muted, Panel } from "../ui/primitives";

const DASH = "—";

function Row({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="flex items-center gap-3 border-t border-black/10 py-2.5 first:border-t-0 first:pt-0">
      <span className="w-20 shrink-0 text-dim">{label}</span>
      <span className="flex min-w-0 flex-1 items-center gap-2 tabular-nums">{children}</span>
    </div>
  );
}

/** Copies the phone number; the outcome is shown inline, not silently dropped. */
function CopyButton({ value }: { value: string }) {
  const [state, setState] = useState<"idle" | "done" | "failed">("idle");
  const copy = () => {
    const write = navigator.clipboard?.writeText(value);
    if (!write) {
      setState("failed");
      return;
    }
    write.then(
      () => setState("done"),
      () => setState("failed"),
    );
  };
  return (
    <>
      <Button variant="ghost" className="h-8 px-3 text-xs" onClick={copy}>{t("ops.sellers.contact.copy")}</Button>
      {state === "idle" ? null : (
        <span role="status" className="text-xs text-dim">
          {state === "done" ? t("ops.sellers.contact.copied") : t("ops.sellers.contact.copyFailed")}
        </span>
      )}
    </>
  );
}

/** Contact person as entered at application. Fields we do not store show a dash. */
export function ContactPanel({ contact }: { contact: string }) {
  const { phone, email } = splitContact(contact);
  return (
    <Panel className="flex flex-col gap-1 text-sm">
      <h2 className="mb-2 font-medium">{t("ops.sellers.contact.title")}</h2>
      <Row label={t("ops.sellers.contact.representative")}><span className="text-dim">{DASH}</span></Row>
      <Row label={t("ops.sellers.contact.phone")}>
        {phone ? <><span>{phone}</span><CopyButton value={phone} /></> : <span className="text-dim">{DASH}</span>}
      </Row>
      <Row label={t("ops.sellers.contact.email")}>
        {email ? <span className="break-all">{email}</span> : <span className="text-dim">{DASH}</span>}
      </Row>
      <Row label={t("ops.sellers.contact.joined")}><span className="text-dim">{DASH}</span></Row>
    </Panel>
  );
}

interface MetricTile {
  label: string;
  value: string;
  sub: string;
  tone: string;
}

function lastWarningSub(warnings: SellerWarning[]): string {
  const last = warnings[0];
  if (!last) return t("ops.sellers.metrics.noWarnings");
  return t("ops.sellers.metrics.warningLast", {
    type: t(`ops.sellers.warning.${last.kind}`),
    date: new Date(last.createdAt).toLocaleDateString(),
  });
}

/** The five prototype tiles, in order. Missing sources render as a dash. */
function metricTiles(m: SellerQualityMetrics): MetricTile[] {
  const over = soldOutOverLimit(m);
  return [
    {
      label: t("ops.sellers.metrics.soldOut"),
      value: formatPercent(m.soldOutRatePercent),
      sub: t("ops.sellers.metrics.soldOutSub", { limit: m.soldOutLimitPercent, cancels: m.soldOutCancels, orders: m.orders }),
      tone: over ? "text-danger" : "",
    },
    {
      label: t("ops.sellers.metrics.avgResponse"),
      value: m.avgResponseHours === null ? DASH : t("ops.sellers.metrics.hours", { hours: m.avgResponseHours.toFixed(1) }),
      sub: t("ops.sellers.metrics.avgResponseSub"),
      tone: "",
    },
    {
      label: t("ops.sellers.metrics.claims"),
      value: formatPercent(m.claimRatePercent),
      sub: t("ops.sellers.metrics.claimsSub", { claims: m.claims }),
      tone: "",
    },
    {
      label: t("ops.sellers.metrics.lateDispatch"),
      value: t("ops.sellers.metrics.lateDispatchCount", { count: m.lateDispatches }),
      sub: t("ops.sellers.metrics.lateDispatchSub"),
      tone: "",
    },
    {
      label: t("ops.sellers.metrics.warnings"),
      value: `${m.warningCount} / ${m.warningLimit}`,
      sub: lastWarningSub(m.warnings),
      tone: m.warningCount >= m.warningLimit ? "text-danger" : "",
    },
  ];
}

function WarningHistory({ warnings }: { warnings: SellerWarning[] }) {
  return (
    <Panel className="flex flex-col gap-3 text-sm">
      <h3 className="font-medium">{t("ops.sellers.metrics.warningHistory")}</h3>
      {warnings.length === 0 ? <Muted>{t("ops.sellers.metrics.noWarnings")}</Muted> : (
        <table className="w-full text-left tabular-nums">
          <thead className="text-dim">
            <tr className="border-b border-black/10">
              <th className="py-2 font-medium">{t("ops.sellers.history.date")}</th>
              <th className="py-2 font-medium">{t("ops.sellers.history.type")}</th>
              <th className="py-2 font-medium">{t("ops.sellers.history.content")}</th>
              <th className="py-2 font-medium">{t("ops.sellers.history.actor")}</th>
            </tr>
          </thead>
          <tbody>
            {warnings.map((w) => (
              <tr key={w.createdAt} className="border-b border-black/5">
                <td className="py-2"><time dateTime={w.createdAt}>{new Date(w.createdAt).toLocaleDateString()}</time></td>
                <td className="py-2">{t(`ops.sellers.warning.${w.kind}`)}</td>
                <td className="py-2 text-dim">{DASH}</td>
                <td className="py-2">{t("ops.sellers.history.actorAuto")}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </Panel>
  );
}

/** Last-30-day quality tiles and the warning history table. */
export function MetricsPanel({ query }: { query: UseQueryResult<SellerQualityMetrics> }) {
  if (query.isPending) return <Loading label={t("ops.sellers.loading")} />;
  if (query.isError) return <Failed message={errorMessage(query.error)} retryLabel={t("ops.sellers.retry")} onRetry={() => void query.refetch()} />;
  const m = query.data;
  return (
    <section className="flex flex-col gap-4">
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-5">
        {metricTiles(m).map((c) => (
          <Panel key={c.label} className="flex flex-col gap-2 p-4">
            <p className="text-sm font-medium text-dim">{c.label}</p>
            <p className={`text-2xl font-semibold tabular-nums ${c.tone}`}>{c.value}</p>
            <Muted>{c.sub}</Muted>
          </Panel>
        ))}
      </div>
      {m.exposureBlockedUntil ? (
        <p className="text-sm text-danger">
          {t("ops.sellers.metrics.exposureUntil", { date: new Date(m.exposureBlockedUntil).toLocaleDateString() })}
        </p>
      ) : null}
      <WarningHistory warnings={m.warnings} />
    </section>
  );
}
