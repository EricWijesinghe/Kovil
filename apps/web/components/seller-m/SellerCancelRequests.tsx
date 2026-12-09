"use client";

import { useCallback, useEffect, useState } from "react";
import {
  approveSellerCancelRequest,
  listSellerCancelRequests,
  rejectSellerCancelRequest,
  type SellerCancelRequest,
} from "@/lib/seller/mobile/api";
import { sellerT } from "@/lib/seller/mobile/i18n";

/** Pending buyer cancel requests with approve (full refund) and reject (S-24). */
export function SellerCancelRequests({ locale }: { locale: string }) {
  const [rows, setRows] = useState<SellerCancelRequest[] | null>(null);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const load = useCallback(
    () => listSellerCancelRequests().then(setRows, () => setFailed(true)),
    [],
  );

  useEffect(() => {
    void load();
  }, [load]);

  async function decide(action: () => Promise<void>) {
    setBusy(true);
    setFailed(false);
    try {
      await action();
      await load();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  }

  if (rows === null && !failed) return null;
  return (
    <section className="k-seller-cancel-requests" aria-label={sellerT(locale, "sellerCancel.title")}>
      <h2 className="k-seller-psub">{sellerT(locale, "sellerCancel.title")}</h2>
      {rows !== null && rows.length === 0 ? <p className="k-seller-psub">{sellerT(locale, "sellerCancel.empty")}</p> : null}
      {rows !== null && rows.length > 0 ? <p className="k-seller-psub">{sellerT(locale, "sellerCancel.approveHelp")}</p> : null}
      <ul>
        {(rows ?? []).map((r) => (
          <li key={r.id}>
            <small>
              {sellerT(locale, "sellerCancel.requested")} · {new Date(r.requestedAt).toLocaleString(locale)}
            </small>
            <button type="button" className="k-seller-btn" disabled={busy} onClick={() => void decide(() => approveSellerCancelRequest(r.id))}>
              {sellerT(locale, "sellerCancel.approve")}
            </button>
            <button type="button" className="k-seller-btn" disabled={busy} onClick={() => void decide(() => rejectSellerCancelRequest(r.id))}>
              {sellerT(locale, "sellerCancel.reject")}
            </button>
          </li>
        ))}
      </ul>
      {failed ? <small role="alert">{sellerT(locale, "seller.load.failed")}</small> : null}
    </section>
  );
}
