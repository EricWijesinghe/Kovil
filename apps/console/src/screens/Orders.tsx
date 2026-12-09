import { useState, type FormEvent } from "react";
import { api } from "../api/instance";
import type { OrderSearch } from "../api/admin";
import type { TrackingAnomalyType } from "../api/types";
import { CursorList } from "../ui/CursorList";
import { Gate } from "../ui/Gate";
import { Badge, Button, Field, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";
import { AnomalyList } from "../orders/AnomalyList";
import { OrderDetailPanel } from "../orders/OrderDetailPanel";
import { toOrderSearch, validateOrderSearch, type OrderSearchErrors } from "../orders/orderSearchRules";

const ANOMALY_TYPES: TrackingAnomalyType[] = ["MISSING_ENTRY", "NOT_COLLECTED_48H", "DELIVERED_NO_COLLECTION", "DUPLICATE_TRACKING"];
type Tab = "all" | TrackingAnomalyType;
const TABS: Tab[] = ["all", ...ANOMALY_TYPES];

/** Staff orders (STAFF+): order search by number, member, seller or tracking, with detail, and the invoice monitor. */
export function OrdersScreen() {
  return <Gate min="STAFF">{() => <OrdersView />}</Gate>;
}

function OrdersView() {
  const [tab, setTab] = useState<Tab>("all");
  const [draft, setDraft] = useState<OrderSearch>({});
  const [applied, setApplied] = useState<OrderSearch>({});
  const [errors, setErrors] = useState<OrderSearchErrors>({});
  const [openId, setOpenId] = useState<string | null>(null);

  const submit = (e: FormEvent) => {
    e.preventDefault();
    const problems = validateOrderSearch(draft);
    setErrors(problems);
    if (Object.keys(problems).length === 0) setApplied(toOrderSearch(draft));
  };

  return (
    <>
      <PageTitle>{t("o.orders")}</PageTitle>
      <div className="mb-4 flex flex-wrap gap-2" role="tablist">
        {TABS.map((k) => (
          <Button key={k} role="tab" variant={tab === k ? "primary" : "ghost"} aria-selected={tab === k} onClick={() => setTab(k)}>
            {t(`ao.tab.${k}`)}
          </Button>
        ))}
      </div>
      {tab === "all" ? (
        <>
          <form className="mb-4 grid gap-3 sm:grid-cols-5" onSubmit={submit} noValidate>
            <Field label={t("ao.orderNo")} value={draft.orderNo ?? ""} aria-invalid={errors.orderNo} onChange={(e) => setDraft({ ...draft, orderNo: e.target.value })} />
            <Field label={t("ao.trackingNo")} value={draft.trackingNo ?? ""} aria-invalid={errors.trackingNo} onChange={(e) => setDraft({ ...draft, trackingNo: e.target.value })} />
            <Field label={t("ao.sellerId")} inputMode="numeric" value={draft.sellerId ?? ""} aria-invalid={errors.sellerId} onChange={(e) => setDraft({ ...draft, sellerId: e.target.value })} />
            <Field label={t("ao.buyerId")} value={draft.buyerId ?? ""} aria-invalid={errors.buyerId} onChange={(e) => setDraft({ ...draft, buyerId: e.target.value })} />
            <div className="flex items-end">
              <Button type="submit">{t("ao.search")}</Button>
            </div>
          </form>
          {Object.keys(errors).map((field) => (
            <p key={field} role="alert" className="mb-2 text-sm text-danger">{t(`ao.invalid.${field}`)}</p>
          ))}
          {openId ? <div className="mb-4"><OrderDetailPanel orderId={openId} onClose={() => setOpenId(null)} /></div> : null}
          <CursorList
            queryKey={["orders", applied]}
            fetchPage={(cursor) => api.orders(cursor, applied)}
            emptyLabel={t("o.queueEmpty")}
            renderItem={(o) => (
              <Panel className="flex flex-wrap items-center justify-between gap-2">
                <span>
                  <button type="button" className="font-medium tabular-nums text-action-text" onClick={() => setOpenId(o.id)}>
                    {o.orderNo}
                  </button>{" "}
                  <span className="text-sm text-dim">{t("cn.orderPlaced")} {o.createdAt.slice(0, 10)}</span>
                  <span className="block text-sm text-dim">{t("order.sellerCount", { count: o.sellerCount })} · {t("ao.buyerId")}: {o.buyerId.slice(0, 8)}</span>
                </span>
                <span className="flex items-center gap-3">
                  <span className="tabular-nums text-action-text">{formatKrw(o.totalKrw)}</span>
                  <Badge label={t(`order.status.${o.status}`)} />
                </span>
              </Panel>
            )}
          />
        </>
      ) : (
        <AnomalyList type={tab} />
      )}
    </>
  );
}
