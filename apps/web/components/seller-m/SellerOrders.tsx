"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { formatKrw } from "@/lib/price";
import { listSellerOrders, type SellerOrder, type SellerOrderStatus } from "@/lib/seller/mobile/api";
import { sellerT } from "@/lib/seller/mobile/i18n";
import { ConfirmOrderButton } from "./ConfirmOrderButton";
import { SellerCancelRequests } from "./SellerCancelRequests";
import { SellerOrderActions } from "./SellerOrderActions";

type TabKey = "all" | "new" | "preparing" | "shipped";
const TABS: readonly { key: TabKey; statuses: readonly SellerOrderStatus[] | null }[] = [
  { key: "all", statuses: null },
  { key: "new", statuses: ["PAID"] },
  { key: "preparing", statuses: ["PREPARING"] },
  { key: "shipped", statuses: ["SHIPPED", "DELIVERED"] },
];

type Loaded = { status: "ready"; orders: SellerOrder[] };
type ListState = { status: "loading" } | { status: "failed" } | Loaded;

export function SellerOrders({ locale }: { locale: string }) {
  const [state, setState] = useState<ListState>({ status: "loading" });
  const [tab, setTab] = useState<TabKey>("new");
  const [selected, setSelected] = useState<ReadonlySet<string>>(new Set());

  const fetchOrders = useCallback(
    () =>
      listSellerOrders().then(
        (page) => setState({ status: "ready", orders: page.items }),
        () => setState({ status: "failed" }),
      ),
    [],
  );

  const load = useCallback(() => {
    setState({ status: "loading" });
    void fetchOrders();
  }, [fetchOrders]);

  useEffect(() => {
    void fetchOrders();
  }, [fetchOrders]);

  const orders = useMemo(() => (state.status === "ready" ? state.orders : []), [state]);
  const visible = useMemo(() => {
    const statuses = TABS.find((t) => t.key === tab)?.statuses ?? null;
    return statuses ? orders.filter((o) => statuses.includes(o.status)) : orders;
  }, [orders, tab]);

  const confirmable = orders.filter((o) => o.status === "PAID" && selected.has(o.id)).map((o) => o.id);

  function toggle(id: string) {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  function onOrderChanged(updated: SellerOrder) {
    setState((prev) =>
      prev.status === "ready" ? { status: "ready", orders: prev.orders.map((o) => (o.id === updated.id ? updated : o)) } : prev,
    );
  }

  function onConfirmed(ids: string[]) {
    const done = new Set(ids);
    setState((prev) =>
      prev.status === "ready"
        ? { status: "ready", orders: prev.orders.map((o) => (done.has(o.id) ? { ...o, status: "PREPARING" } : o)) }
        : prev,
    );
    setSelected(new Set());
  }

  if (state.status === "failed") {
    return (
      <div className="k-seller-state" role="alert">
        <p>{sellerT(locale, "seller.load.failed")}</p>
        <button type="button" className="k-seller-retry" onClick={load}>
          {sellerT(locale, "seller.load.retry")}
        </button>
      </div>
    );
  }

  return (
    <section className="k-seller-orders">
      <h1>{sellerT(locale, "seller.orders.title")}</h1>
      <SellerCancelRequests locale={locale} />
      <div className="k-seller-tabs-status" role="tablist">
        {TABS.map((t) => (
          <button
            key={t.key}
            type="button"
            role="tab"
            aria-selected={tab === t.key}
            className="k-seller-status-tab"
            onClick={() => setTab(t.key)}
          >
            {sellerT(locale, `seller.orders.tabs.${t.key}`)}
          </button>
        ))}
      </div>

      {state.status === "loading" ? <div className="k-seller-state" aria-busy="true" /> : null}
      {state.status === "ready" && visible.length === 0 ? (
        <p className="k-seller-empty">{sellerT(locale, "seller.orders.empty")}</p>
      ) : null}

      <ul className="k-seller-cards-list">
        {visible.map((order) => {
          const item = order.items[0];
          const canSelect = order.status === "PAID";
          return (
            <li key={order.id} className="k-seller-order-card">
              {canSelect ? (
                <input
                  type="checkbox"
                  className="k-seller-check"
                  checked={selected.has(order.id)}
                  onChange={() => toggle(order.id)}
                  aria-label={sellerT(locale, "seller.orders.select", { id: order.id.slice(0, 8) })}
                />
              ) : null}
              <span className="k-seller-row-body">
                <strong>{item?.productTitle ?? order.id.slice(0, 8)}</strong>
                <small>
                  {item ? `${item.size} / ${item.color} · ${sellerT(locale, "seller.orders.qty", { qty: item.qty })}` : ""}
                </small>
                <small>{sellerT(locale, `seller.orders.status.${order.status}`)}</small>
              </span>
              <span className="k-seller-row-amount">{formatKrw(order.subtotalKrw, locale)}</span>
              <SellerOrderActions locale={locale} order={order} onChanged={onOrderChanged} />
            </li>
          );
        })}
      </ul>

      <ConfirmOrderButton locale={locale} orderIds={confirmable} onConfirmed={onConfirmed} />
    </section>
  );
}
