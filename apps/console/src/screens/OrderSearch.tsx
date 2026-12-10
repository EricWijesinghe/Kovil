import { useState, type FormEvent } from "react";
import { useSearch } from "@tanstack/react-router";
import { api } from "../api/instance";
import type { OrderSearch as OrderSearchParams } from "../api/admin";
import type { AdminOrderItem } from "../api/types";
import { CursorList } from "../ui/CursorList";
import { Gate } from "../ui/Gate";
import { Badge, Button, Field, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";
import { DASH } from "../orders/orderDrawerRules";
import { OrderDetailPanel } from "../orders/OrderDetailPanel";
import { toOrderSearch, validateOrderSearch, type OrderSearchErrors } from "../orders/orderSearchRules";

const GRID = "grid grid-cols-[1.2fr_1.2fr_0.8fr_1fr_0.8fr_0.8fr] items-center gap-3 px-3 py-3 text-sm";

/** Staff order search (STAFF+, A-17/A-18): search by number, member, seller or tracking; row opens the detail drawer. */
export function OrderSearchScreen() {
  return <Gate min="STAFF">{() => <OrderSearchView />}</Gate>;
}

function OrderSearchView() {
  const { q } = useSearch({ strict: false }) as { q?: string };
  const [draft, setDraft] = useState<OrderSearchParams>(() => (q ? { orderNo: q } : {}));
  const [applied, setApplied] = useState<OrderSearchParams>(() => toOrderSearch(q ? { orderNo: q } : {}));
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
      <PageTitle>{t("ao.search.title")}</PageTitle>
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
      <div className="hidden border-b border-hairline text-dim sm:block">
        <div className={GRID}>
          <span>{t("ao.orderNo")}</span>
          <span>{t("ao.col.member")}</span>
          <span>{t("ao.col.seller")}</span>
          <span>{t("ao.col.product")}</span>
          <span>{t("ao.col.payment")}</span>
          <span>{t("ao.col.status")}</span>
        </div>
      </div>
      <CursorList
        queryKey={["orders", applied]}
        fetchPage={(cursor) => api.orders(cursor, applied)}
        emptyLabel={t("o.queueEmpty")}
        renderItem={(o) => <OrderRow order={o} onOpen={() => setOpenId(o.id)} />}
      />
      {openId ? <OrderDetailPanel orderId={openId} onClose={() => setOpenId(null)} /> : null}
    </>
  );
}

function OrderRow({ order, onOpen }: { order: AdminOrderItem; onOpen: () => void }) {
  const cancelled = order.status === "CANCELLED";
  return (
    <button type="button" onClick={onOpen} className={`${GRID} w-full border-b border-hairline text-left hover:bg-black/[0.03]`}>
      <span className="font-medium tabular-nums">{order.orderNo}</span>
      <span className="tabular-nums text-dim">{order.buyerId.slice(0, 8)}…</span>
      <span className="text-dim">{t("order.sellerCount", { count: order.sellerCount })}</span>
      <span className="text-dim">{DASH}</span>
      <span className="tabular-nums">{formatKrw(order.totalKrw)}</span>
      <span>
        <Badge label={t(`order.status.${order.status}`)} tone={cancelled ? "danger" : "neutral"} />
      </span>
    </button>
  );
}
