import { useState, type FormEvent } from "react";
import { useSearch } from "@tanstack/react-router";
import { api } from "../api/instance";
import type { OrderSearch as OrderSearchParams } from "../api/admin";
import type { AdminOrderItem } from "../api/types";
import { CursorList } from "../ui/CursorList";
import { Gate } from "../ui/Gate";
import { Badge, Button, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";
import { DASH } from "../orders/orderDrawerRules";
import { OrderDetailPanel } from "../orders/OrderDetailPanel";
import { classifyOrderQuery, toOrderSearch, validateOrderSearch, type OrderSearchErrors } from "../orders/orderSearchRules";

const GRID = "grid grid-cols-[1.2fr_1.2fr_0.8fr_1fr_0.8fr_0.8fr] items-center gap-3 px-3 py-3 text-sm";

/** Staff order search (STAFF+, A-17/A-18): search by number, member, seller or tracking; row opens the detail drawer. */
export function OrderSearchScreen() {
  return <Gate min="STAFF">{() => <OrderSearchView />}</Gate>;
}

function OrderSearchView() {
  const { q } = useSearch({ strict: false }) as { q?: string };
  const [term, setTerm] = useState(q ?? "");
  const [applied, setApplied] = useState<OrderSearchParams>(() => toOrderSearch(classifyOrderQuery(q ?? "")));
  const [errors, setErrors] = useState<OrderSearchErrors>({});
  const [openId, setOpenId] = useState<string | null>(null);

  const submit = (e: FormEvent) => {
    e.preventDefault();
    const draft = classifyOrderQuery(term);
    const problems = validateOrderSearch(draft);
    setErrors(problems);
    if (Object.keys(problems).length === 0) setApplied(toOrderSearch(draft));
  };

  return (
    <>
      <PageTitle>{t("ao.search.title")}</PageTitle>
      <form className="mb-4 flex flex-wrap items-end gap-2" onSubmit={submit} noValidate role="search">
        <label className="min-w-[280px] flex-1">
          <span className="sr-only">{t("ao.searchBox")}</span>
          <input
            className="glass min-h-11 w-full px-3 text-ink"
            placeholder={t("ao.searchBox")}
            value={term}
            aria-invalid={Object.keys(errors).length > 0}
            onChange={(e) => setTerm(e.target.value)}
          />
        </label>
        <Button type="submit" variant="ghost">{t("ao.search")}</Button>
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
