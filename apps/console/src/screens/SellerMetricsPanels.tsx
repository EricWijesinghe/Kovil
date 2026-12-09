import type { UseQueryResult } from "@tanstack/react-query";
import { contactHref, formatPercent, soldOutOverLimit } from "../ops/sellerMetrics";
import type { SellerQualityMetrics } from "../api/ops";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Failed, Loading, Muted, Panel } from "../ui/primitives";

/** Contact person as entered at application: phone or email, linked so staff can act on it. */
export function ContactPanel({ contact }: { contact: string }) {
  const href = contactHref(contact);
  return (
    <Panel className="flex flex-col gap-2 text-sm">
      <h2 className="font-medium">{t("ops.sellers.contact.title")}</h2>
      {href ? (
        <a href={href} className="tabular-nums text-ink underline">{contact.trim()}</a>
      ) : (
        <Muted>{t("ops.sellers.contact.none")}</Muted>
      )}
    </Panel>
  );
}

/** Last-30-day quality cards and sold-out warning history. */
export function MetricsPanel({ query }: { query: UseQueryResult<SellerQualityMetrics> }) {
  if (query.isPending) return <Loading label={t("ops.sellers.loading")} />;
  if (query.isError) return <Failed message={errorMessage(query.error)} retryLabel={t("ops.sellers.retry")} onRetry={() => void query.refetch()} />;
  const m = query.data;
  const over = soldOutOverLimit(m);
  const cards = [
    { label: t("ops.sellers.metrics.soldOut"), value: formatPercent(m.soldOutRatePercent), sub: t("ops.sellers.metrics.soldOutSub", { limit: m.soldOutLimitPercent, cancels: m.soldOutCancels, orders: m.orders }), tone: over ? "text-danger" : "" },
    { label: t("ops.sellers.metrics.claims"), value: formatPercent(m.claimRatePercent), sub: t("ops.sellers.metrics.claimsSub", { claims: m.claims }), tone: "" },
    { label: t("ops.sellers.metrics.warnings"), value: `${m.warningCount} / ${m.warningLimit}`, sub: t("ops.sellers.metrics.warningsSub"), tone: m.warningCount >= m.warningLimit ? "text-danger" : "" },
    { label: t("ops.sellers.metrics.exposure"), value: m.exposureBlockedUntil ? new Date(m.exposureBlockedUntil).toLocaleDateString() : t("ops.sellers.metrics.exposureNone"), sub: t("ops.sellers.metrics.exposureSub"), tone: m.exposureBlockedUntil ? "text-danger" : "" },
  ];
  return (
    <section className="flex flex-col gap-3">
      <h2 className="text-sm font-medium text-dim">{t("ops.sellers.metrics.title")}</h2>
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {cards.map((c) => (
          <Panel key={c.label} className="flex flex-col gap-2 p-4">
            <p className="text-sm font-medium text-dim">{c.label}</p>
            <p className={`text-2xl font-semibold tabular-nums ${c.tone}`}>{c.value}</p>
            <Muted>{c.sub}</Muted>
          </Panel>
        ))}
      </div>
      <Muted>{t("ops.sellers.metrics.pending")}</Muted>
      <Panel className="flex flex-col gap-2 text-sm">
        <h3 className="font-medium">{t("ops.sellers.metrics.warningHistory")}</h3>
        {m.warnings.length === 0 ? <Muted>{t("ops.sellers.metrics.noWarnings")}</Muted> : null}
        <ul className="flex flex-col gap-1">
          {m.warnings.map((w) => (
            <li key={w.createdAt} className="flex justify-between gap-2 tabular-nums">
              <span>{t(`ops.sellers.warning.${w.kind}`)}</span>
              <time dateTime={w.createdAt} className="text-dim">{new Date(w.createdAt).toLocaleDateString()}</time>
            </li>
          ))}
        </ul>
      </Panel>
    </section>
  );
}
