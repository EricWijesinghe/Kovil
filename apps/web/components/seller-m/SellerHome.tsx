"use client";

import { useCallback, useEffect, useState } from "react";
import { formatKrw } from "@/lib/price";
import {
  countSellerReturns,
  getSellerPenalties,
  getSellerSettlement,
  listSellerCancelRequests,
  listSellerOrders,
  type SellerOrder,
  type SellerPenaltyStatus,
} from "@/lib/seller/mobile/api";
import { sellerT } from "@/lib/seller/mobile/i18n";
import { penaltyAlert } from "@/lib/seller/mobile/penalty";
import { countToday, type TodayCounts } from "@/lib/seller/mobile/today";
import { NumberCard, type CardTone } from "./NumberCard";
import { OrderRow } from "./OrderRow";

type Ready = { status: "ready"; counts: TodayCounts; recent: SellerOrder[]; expectedKrw: number; penalty: SellerPenaltyStatus };
type HomeState = { status: "loading" } | { status: "failed" } | Ready;

const CARDS: readonly { key: keyof TodayCounts; tone: CardTone; path: string }[] = [
  { key: "newOrders", tone: "action", path: "/seller/orders" },
  { key: "shipDeadline", tone: "warning", path: "/seller" },
  { key: "trackingMissing", tone: "action", path: "/seller/orders" },
  { key: "chats", tone: "action", path: "/seller/chat" },
  { key: "claims", tone: "action", path: "/seller" },
  { key: "cancelRequests", tone: "action", path: "/seller/orders" },
];

const RECENT_LIMIT = 5;

async function loadHome(): Promise<Ready> {
  const [page, claims, settlement, cancelRequests, penalty] = await Promise.all([
    listSellerOrders(),
    countSellerReturns("REQUESTED"),
    getSellerSettlement(),
    listSellerCancelRequests(),
    getSellerPenalties(),
  ]);
  return {
    status: "ready",
    counts: countToday(page.items, claims, cancelRequests.length),
    recent: page.items.slice(0, RECENT_LIMIT),
    expectedKrw: settlement.expectedKrw,
    penalty,
  };
}

const todayLabel = (locale: string): string =>
  new Intl.DateTimeFormat(locale === "ko" ? "ko-KR" : "en-US", {
    month: "short",
    day: "numeric",
    weekday: "short",
    timeZone: "Asia/Seoul",
  }).format(new Date());

export function SellerHome({ locale }: { locale: string }) {
  const [state, setState] = useState<HomeState>({ status: "loading" });

  const fetchHome = useCallback(
    () => loadHome().then(setState, () => setState({ status: "failed" })),
    [],
  );

  const load = useCallback(() => {
    setState({ status: "loading" });
    void fetchHome();
  }, [fetchHome]);

  useEffect(() => {
    void fetchHome();
  }, [fetchHome]);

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

  if (state.status === "loading") {
    return <div className="k-seller-state" aria-busy="true" />;
  }

  return (
    <section className="k-seller-home">
      <header className="k-seller-home-head">
        <h1>{sellerT(locale, "seller.home.title")}</h1>
        <p className="k-seller-date">{todayLabel(locale)}</p>
        <p className="k-seller-settlement">
          {sellerT(locale, "seller.home.settlement", { amount: formatKrw(state.expectedKrw, locale) })}
        </p>
      </header>

      {(() => {
        const alert = penaltyAlert(state.penalty);
        return alert ? (
          <div className="k-seller-alert" role="alert">
            <p>{sellerT(locale, alert.key, { count: alert.count, limit: alert.limit })}</p>
            <a href={`/${locale}/seller/notices`}>{sellerT(locale, "seller.notices.title")}</a>
          </div>
        ) : null;
      })()}

      <div className="k-seller-cards" role="list" aria-label={sellerT(locale, "seller.home.cardsAria")}>
        {CARDS.map((card) => (
          <div role="listitem" key={card.key}>
            <NumberCard
              label={sellerT(locale, `seller.cards.${card.key}`)}
              value={state.counts[card.key]}
              tone={card.tone}
              href={`/${locale}${card.path}`}
              unavailableLabel={sellerT(locale, "seller.home.unavailable")}
            />
          </div>
        ))}
      </div>

      <h2 className="k-seller-section">{sellerT(locale, "seller.home.recent")}</h2>
      {state.recent.length === 0 ? (
        <p className="k-seller-empty">{sellerT(locale, "seller.home.empty")}</p>
      ) : (
        <ul className="k-seller-list">
          {state.recent.map((order) => (
            <OrderRow key={order.id} locale={locale} order={order} />
          ))}
        </ul>
      )}
      <a className="k-seller-link" href={`/${locale}/seller/orders`}>
        {sellerT(locale, "seller.home.viewAll")}
      </a>
    </section>
  );
}
