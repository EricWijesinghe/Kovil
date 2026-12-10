"use client";

import { useState } from "react";
import { soldOutSellerOrder, type SellerOrder } from "@/lib/seller/mobile/api";
import { sellerT } from "@/lib/seller/mobile/i18n";
import { SOLD_OUT_REASONS, canMarkSoldOut, type SoldOutReason } from "@/lib/seller/mobile/orderActions";

export type SellerOrderActionsProps = {
  locale: string;
  order: SellerOrder;
  /** Called with the server's updated order after a successful action. */
  onChanged: (order: SellerOrder) => void;
};

/** Per-order sold-out cancel (S-23). Buyer cancel requests are decided in SellerCancelRequests. */
export function SellerOrderActions({ locale, order, onChanged }: SellerOrderActionsProps) {
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const [reason, setReason] = useState<SoldOutReason>("OUT_OF_STOCK");

  async function run(action: () => Promise<SellerOrder>) {
    setBusy(true);
    setFailed(false);
    try {
      onChanged(await action());
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="k-seller-order-actions">
      {canMarkSoldOut(order) ? (
        <>
          <p className="k-seller-psub">{sellerT(locale, "sellerSoldOut.notice")}</p>
          <select
            aria-label={sellerT(locale, "sellerSoldOut.confirm")}
            value={reason}
            onChange={(e) => setReason(e.target.value as SoldOutReason)}
          >
            {SOLD_OUT_REASONS.map((r) => (
              <option key={r} value={r}>
                {sellerT(locale, `sellerSoldOut.reason.${r}`)}
              </option>
            ))}
          </select>
          <button type="button" className="k-seller-btn" disabled={busy} onClick={() => void run(() => soldOutSellerOrder(order.id, reason))}>
            {sellerT(locale, "sellerSoldOut.confirm")}
          </button>
        </>
      ) : null}
      {failed ? <small role="alert">{sellerT(locale, "seller.load.failed")}</small> : null}
    </div>
  );
}
