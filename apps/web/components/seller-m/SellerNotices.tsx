"use client";

import { useEffect, useState } from "react";
import { getSellerPenalties, listSellerNotices, type SellerNotice, type SellerPenaltyStatus } from "@/lib/seller/mobile/api";
import { sellerT } from "@/lib/seller/mobile/i18n";
import { penaltyAlert } from "@/lib/seller/mobile/penalty";

type State = { status: "loading" } | { status: "failed" } | { status: "ready"; notices: SellerNotice[]; penalty: SellerPenaltyStatus };

/** Seller notices (commission changes announced 30 days ahead) and the full warning history (S-31, S-34). */
export function SellerNotices({ locale }: { locale: string }) {
  const [state, setState] = useState<State>({ status: "loading" });

  useEffect(() => {
    Promise.all([listSellerNotices(), getSellerPenalties()]).then(
      ([notices, penalty]) => setState({ status: "ready", notices, penalty }),
      () => setState({ status: "failed" }),
    );
  }, []);

  if (state.status === "loading") return <div className="k-seller-state" aria-busy="true" />;
  if (state.status === "failed") return <div className="k-seller-state" role="alert"><p>{sellerT(locale, "seller.load.failed")}</p></div>;

  const alert = penaltyAlert(state.penalty);
  return (
    <section className="k-seller-home">
      <h1>{sellerT(locale, "seller.notices.title")}</h1>
      {alert ? <p className="k-seller-alert" role="alert">{sellerT(locale, alert.key, { count: alert.count, limit: alert.limit })}</p> : null}
      <h2 className="k-seller-section">{sellerT(locale, "seller.notices.notices")}</h2>
      {state.notices.length === 0 ? <p className="k-seller-empty">{sellerT(locale, "seller.notices.noNotices")}</p> : null}
      <ul className="k-seller-list">
        {state.notices.map((n) => (
          <li key={n.id}>
            {sellerT(locale, "seller.notices.commission", { rate: n.ratePercent, date: n.effectiveAt.slice(0, 10) })}
          </li>
        ))}
      </ul>
      <h2 className="k-seller-section">{sellerT(locale, "seller.notices.history")}</h2>
      {state.penalty.history.length === 0 ? <p className="k-seller-empty">{sellerT(locale, "seller.notices.noHistory")}</p> : null}
      <ul className="k-seller-list">
        {state.penalty.history.map((e) => (
          <li key={`${e.kind}-${e.createdAt}`}>
            {sellerT(locale, `seller.notices.penalty.${e.kind}`)} · {e.createdAt.slice(0, 10)}
          </li>
        ))}
      </ul>
    </section>
  );
}
