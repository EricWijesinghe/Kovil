"use client";

import { useCallback, useEffect, useState } from "react";
import {
  approveSellerCancelRequest,
  listSellerCancelRequests,
  rejectSellerCancelRequest,
  type SellerCancelRequest,
} from "@/lib/seller/mobile/api";
import { sellerT } from "@/lib/seller/mobile/i18n";

/**
 * Pending buyer cancel requests (S-24): approve with a full refund before shipment; after shipment
 * only reject, typing the tracking number on record (the buyer then goes the return route).
 */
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

  async function decide(action: () => Promise<void>): Promise<boolean> {
    setBusy(true);
    setFailed(false);
    try {
      await action();
      await load();
      return true;
    } catch {
      setFailed(true);
      return false;
    } finally {
      setBusy(false);
    }
  }

  if (rows === null && !failed) return null;
  return (
    <section className="k-seller-cancel-requests" aria-label={sellerT(locale, "sellerCancel.title")}>
      <h2 className="k-seller-psub">{sellerT(locale, "sellerCancel.title")}</h2>
      {rows !== null && rows.length === 0 ? <p className="k-seller-psub">{sellerT(locale, "sellerCancel.empty")}</p> : null}
      <ul>
        {(rows ?? []).map((r) => (
          <li key={r.id}>
            <small>
              {sellerT(locale, "sellerCancel.requested")} · {new Date(r.requestedAt).toLocaleString(locale)}
            </small>
            {r.shipped ? (
              <RejectForm locale={locale} busy={busy} onReject={(trackingNo) => decide(() => rejectSellerCancelRequest(r.id, trackingNo))} />
            ) : (
              <>
                <p className="k-seller-psub">{sellerT(locale, "sellerCancel.approveHelp")}</p>
                <button type="button" className="k-seller-btn" disabled={busy} onClick={() => void decide(() => approveSellerCancelRequest(r.id))}>
                  {sellerT(locale, "sellerCancel.approve")}
                </button>
              </>
            )}
          </li>
        ))}
      </ul>
      {failed ? <small role="alert">{sellerT(locale, "seller.load.failed")}</small> : null}
    </section>
  );
}

/** Reject after shipment: the tracking number is required; the server checks it against the record. */
function RejectForm({ locale, busy, onReject }: { locale: string; busy: boolean; onReject: (trackingNo: string) => Promise<boolean> }) {
  const [typed, setTyped] = useState("");
  const [missing, setMissing] = useState(false);
  const reject = () => {
    const trackingNo = typed.trim();
    setMissing(trackingNo.length === 0);
    if (trackingNo.length > 0) void onReject(trackingNo);
  };
  return (
    <>
      <p className="k-seller-psub">{sellerT(locale, "sellerCancel.rejectHelp")}</p>
      <input aria-label={sellerT(locale, "sellerCancel.trackingNo")} value={typed} onChange={(e) => setTyped(e.target.value)} />
      {missing ? <small role="alert">{sellerT(locale, "sellerCancel.errorTracking")}</small> : null}
      <button type="button" className="k-seller-btn" disabled={busy} onClick={reject}>
        {sellerT(locale, "sellerCancel.reject")}
      </button>
    </>
  );
}
