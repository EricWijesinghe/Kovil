"use client";

import { useEffect, useState } from "react";
import type { Locale } from "@/lib/locales";
import { t } from "@/lib/messages";
import {
  countSellerReturns,
  listAllSellerOrders,
  listAllSellerProducts,
  listSellerCancelRequests,
  listSellerThreads,
  type SellerOrder,
} from "@/lib/seller/mobile/api";
import { countChatsAwaitingReply, countToday, deadlineOrders, type TodayCounts } from "@/lib/seller/mobile/today";
import { NumberCard, type CardTone } from "./NumberCard";
import { OrderRow } from "./OrderRow";

type Ready = { status: "ready"; counts: TodayCounts; orders: SellerOrder[] };
type HomeState = { status: "loading" } | { status: "failed" } | Ready;

type CardDef = { key: keyof TodayCounts; tone: CardTone; path?: string };

/** Paths follow the prototype's list screens; a card without a path has no list screen yet. */
const CARDS: readonly CardDef[] = [
  { key: "newOrders", tone: "action", path: "/seller/orders?tab=new" },
  { key: "shipDeadline", tone: "warning", path: "/seller/orders?tab=preparing" },
  { key: "trackingMissing", tone: "action", path: "/seller/orders?tab=preparing" },
  { key: "chats", tone: "action", path: "/chat" },
  { key: "claims", tone: "action" },
  { key: "cancelRequests", tone: "action", path: "/seller/orders" },
  { key: "deletedProducts", tone: "warning" },
];

const DEADLINE_LIMIT = 5;
const RECENT_LIMIT = 5;

async function loadHome(): Promise<Ready> {
  const [orders, threads, claims, products, cancelRequests] = await Promise.all([
    listAllSellerOrders(),
    listSellerThreads(),
    countSellerReturns("REQUESTED"),
    listAllSellerProducts(),
    listSellerCancelRequests(),
  ]);
  const counts = countToday(
    orders,
    {
      claims,
      chats: countChatsAwaitingReply(threads),
      deletedProducts: products.filter((p) => p.status === "TAKEN_DOWN").length,
      cancelRequests: cancelRequests.length,
    },
    Date.now(),
  );
  return { status: "ready", counts, orders };
}

const todayLabel = (locale: Locale): string =>
  new Intl.DateTimeFormat(locale === "ko" ? "ko-KR" : "en-US", {
    month: "short",
    day: "numeric",
    weekday: "short",
    timeZone: "Asia/Seoul",
  }).format(new Date());

function alertLines(locale: Locale, counts: TodayCounts): string[] {
  const lines: string[] = [];
  if (counts.deletedProducts > 0) lines.push(t(locale, "seller.home.alertDeleted", { count: counts.deletedProducts }));
  if (counts.shipDeadline > 0) lines.push(t(locale, "seller.home.alertDeadline", { count: counts.shipDeadline }));
  return lines;
}

export function SellerHome({ locale }: { locale: Locale }) {
  const [state, setState] = useState<HomeState>({ status: "loading" });
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let live = true;
    loadHome().then(
      (ready) => live && setState(ready),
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

  if (state.status === "loading") {
    return (
      <div className="k-seller-state" role="status" aria-busy="true">
        {t(locale, "seller.home.loading")}
      </div>
    );
  }

  const alerts = alertLines(locale, state.counts);
  const deadlines = deadlineOrders(state.orders, DEADLINE_LIMIT);
  const recent = state.orders.slice(0, RECENT_LIMIT);

  return (
    <section className="k-seller-home">
      <header className="k-seller-home-head">
        <h1>{t(locale, "seller.home.title")}</h1>
        <p className="k-seller-date">{todayLabel(locale)}</p>
      </header>

      <div className="k-seller-cards" role="list" aria-label={t(locale, "seller.home.cardsAria")}>
        {CARDS.map((card) => (
          <div role="listitem" key={card.key}>
            <NumberCard
              label={t(locale, `seller.cards.${card.key}`)}
              value={state.counts[card.key]}
              tone={card.tone}
              href={card.path === undefined ? undefined : `/${locale}${card.path}`}
              unavailableLabel={t(locale, "seller.home.unavailable")}
            />
          </div>
        ))}
      </div>

      {alerts.length > 0 ? (
        <>
          <h2 className="k-seller-section">{t(locale, "seller.home.alerts")}</h2>
          <ul className="k-seller-alerts" role="list">
            {alerts.map((line) => (
              <li key={line} className="k-seller-alert">
                {line}
              </li>
            ))}
          </ul>
        </>
      ) : null}

      <h2 className="k-seller-section">{t(locale, "seller.home.deadlines")}</h2>
      {deadlines.length === 0 ? (
        <p className="k-seller-empty">{t(locale, "seller.home.deadlinesEmpty")}</p>
      ) : (
        <ul className="k-seller-list">
          {deadlines.map((order) => (
            <OrderRow key={order.id} locale={locale} order={order} />
          ))}
        </ul>
      )}

      <h2 className="k-seller-section">{t(locale, "seller.home.recent")}</h2>
      {recent.length === 0 ? (
        <p className="k-seller-empty">{t(locale, "seller.home.empty")}</p>
      ) : (
        <ul className="k-seller-list">
          {recent.map((order) => (
            <OrderRow key={order.id} locale={locale} order={order} />
          ))}
        </ul>
      )}
      <a className="k-seller-link" href={`/${locale}/seller/orders`}>
        {t(locale, "seller.home.viewAll")}
      </a>
    </section>
  );
}
