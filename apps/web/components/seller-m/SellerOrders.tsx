"use client";

import { useEffect, useMemo, useState } from "react";
import type { Locale } from "@/lib/locales";
import { t } from "@/lib/messages";
import { formatKrw } from "@/lib/price";
import { listAllSellerOrders, type SellerOrder } from "@/lib/seller/mobile/api";
import { filterOrders, formatDeadline, ORDER_TABS, type OrderTabKey } from "@/lib/seller/mobile/orders";
import { isUnshipped } from "@/lib/seller/mobile/today";
import { ConfirmOrderButton } from "./ConfirmOrderButton";
import { SellerCancelRequests } from "./SellerCancelRequests";
import { SellerOrderActions } from "./SellerOrderActions";

type ListState =
  | { status: "loading" }
  | { status: "failed" }
  | { status: "ready"; orders: SellerOrder[]; loadedAt: number };

/** initialTab comes from the ?tab= query the home cards link with, read on the server. */
export function SellerOrders({ locale, initialTab = "new" }: { locale: Locale; initialTab?: OrderTabKey }) {
  const [state, setState] = useState<ListState>({ status: "loading" });
  const [attempt, setAttempt] = useState(0);
  const [tab, setTab] = useState<OrderTabKey>(initialTab);
  const [query, setQuery] = useState("");
  const [recentOnly, setRecentOnly] = useState(false);
  const [selected, setSelected] = useState<ReadonlySet<string>>(new Set());

  useEffect(() => {
    let live = true;
    listAllSellerOrders().then(
      (orders) => live && setState({ status: "ready", orders, loadedAt: Date.now() }),
      () => live && setState({ status: "failed" }),
    );
    return () => {
      live = false;
    };
  }, [attempt]);

  const retry = () => {
    setState({ status: "loading" });
    setAttempt((n) => n + 1);
  };

  const orders = useMemo(() => (state.status === "ready" ? state.orders : []), [state]);
  const loadedAt = state.status === "ready" ? state.loadedAt : 0;
  const visible = useMemo(
    () => filterOrders(orders, { tab, query, recentOnly }, loadedAt),
    [orders, tab, query, recentOnly, loadedAt],
  );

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
        ? { ...prev, orders: prev.orders.map((o) => (done.has(o.id) ? { ...o, status: "PREPARING" } : o)) }
        : prev,
    );
    setSelected(new Set());
  }

  if (state.status === "failed") {
    return (
      <div className="k-seller-state" role="alert">
        <p>{t(locale, "seller.load.failed")}</p>
        <button type="button" className="k-seller-retry" onClick={retry}>
          {t(locale, "seller.load.retry")}
        </button>
      </div>
    );
  }

  return (
    <section className="k-seller-orders">
      <h1>{t(locale, "seller.orders.title")}</h1>
      <input
        type="search"
        className="k-seller-search"
        value={query}
        onChange={(event) => setQuery(event.target.value)}
        placeholder={t(locale, "seller.orders.search")}
        aria-label={t(locale, "seller.orders.search")}
      />
      <SellerCancelRequests locale={locale} />
      <div className="k-seller-tabs-status" role="tablist">
        {ORDER_TABS.map((item) => (
          <button
            key={item.key}
            type="button"
            role="tab"
            aria-selected={tab === item.key}
            className="k-seller-status-tab"
            onClick={() => setTab(item.key)}
          >
            {t(locale, `seller.orders.tabs.${item.key}`)}
          </button>
        ))}
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={recentOnly}
        className="k-seller-status-tab"
        onClick={() => setRecentOnly((on) => !on)}
      >
        {t(locale, "seller.orders.last7Days")}
      </button>

      {state.status === "loading" ? (
        <div className="k-seller-state" role="status" aria-busy="true">
          {t(locale, "seller.orders.loading")}
        </div>
      ) : null}
      {state.status === "ready" && visible.length === 0 ? (
        <p className="k-seller-empty">{t(locale, "seller.orders.empty")}</p>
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
                  aria-label={t(locale, "seller.orders.select", { id: order.orderNo })}
                />
              ) : null}
              <span className="k-seller-row-body">
                <strong>{item?.productTitle ?? order.orderNo}</strong>
                <small>{t(locale, "seller.orders.orderNo", { orderNo: order.orderNo })}</small>
                <small>
                  {item ? `${item.size} / ${item.color} · ${t(locale, "seller.orders.qty", { qty: item.qty })}` : ""}
                </small>
                <small>{t(locale, `seller.orders.status.${order.status}`)}</small>
                {isUnshipped(order) && order.shipDeadlineAt !== null ? (
                  <small>
                    {t(locale, "seller.orders.deadline", { deadline: formatDeadline(order.shipDeadlineAt, locale) })}
                  </small>
                ) : null}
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
