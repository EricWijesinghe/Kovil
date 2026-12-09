"use client";

import { useState } from "react";
import {
  approveSellerCancelRequest,
  rejectSellerCancelRequest,
  soldOutSellerOrder,
  type SellerOrder,
} from "@/lib/seller/mobile/api";
import { sellerT } from "@/lib/seller/mobile/i18n";
import {
  SOLD_OUT_REASONS,
  canApproveCancelRequest,
  canMarkSoldOut,
  canRejectCancelRequest,
  trackingMatches,
  type SoldOutReason,
} from "@/lib/seller/mobile/orderActions";

export type SellerOrderActionsProps = {
  locale: string;
  order: SellerOrder;
  /** Called with the server's updated order after a successful action. */
  onChanged: (order: SellerOrder) => void;
};

/** Per-order sold-out cancel and buyer cancel-request decisions (S-23, S-24). */
export function SellerOrderActions({ locale, order, onChanged }: SellerOrderActionsProps) {
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const [reason, setReason] = useState<SoldOutReason>("OUT_OF_STOCK");
  const [typed, setTyped] = useState("");
  const [trackingError, setTrackingError] = useState(false);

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

  function reject() {
    if (!trackingMatches(typed, order)) {
      setTrackingError(true);
      return;
    }
    setTrackingError(false);
    void run(() => rejectSellerCancelRequest(order.id, typed.trim()));
  }

  return (
    <div className="k-seller-order-actions">
      {order.cancelRequest === "PENDING" ? <small>{sellerT(locale, "sellerCancel.requested")}</small> : null}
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
      {canApproveCancelRequest(order) ? (
        <button type="button" className="k-seller-btn" disabled={busy} onClick={() => void run(() => approveSellerCancelRequest(order.id))}>
          {sellerT(locale, "sellerCancel.approve")}
        </button>
      ) : null}
      {canRejectCancelRequest(order) ? (
        <>
          <p className="k-seller-psub">{sellerT(locale, "sellerCancel.rejectHelp")}</p>
          <input
            aria-label={sellerT(locale, "sellerCancel.trackingNo")}
            value={typed}
            onChange={(e) => setTyped(e.target.value)}
          />
          {trackingError ? <small role="alert">{sellerT(locale, "sellerCancel.errorTracking")}</small> : null}
          <button type="button" className="k-seller-btn" disabled={busy} onClick={reject}>
            {sellerT(locale, "sellerCancel.reject")}
          </button>
        </>
      ) : null}
      {failed ? <small role="alert">{sellerT(locale, "seller.load.failed")}</small> : null}
    </div>
  );
}
