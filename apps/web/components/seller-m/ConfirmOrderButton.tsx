"use client";

import { useState } from "react";
import type { Locale } from "@/lib/locales";
import { t } from "@/lib/messages";
import { confirmSellerOrder } from "@/lib/seller/mobile/api";

export type ConfirmOrderButtonProps = {
  locale: Locale;
  orderIds: readonly string[];
  onConfirmed: (confirmedIds: string[]) => void;
  /** Injected in tests; defaults to the seller API. */
  confirm?: (id: string) => Promise<unknown>;
};

/** Fixed black bottom button with the selected count. Confirms one by one (phase2 3.2). */
export function ConfirmOrderButton({ locale, orderIds, onConfirmed, confirm = confirmSellerOrder }: ConfirmOrderButtonProps) {
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const disabled = busy || orderIds.length === 0;

  async function run() {
    setBusy(true);
    setFailed(false);
    const done: string[] = [];
    try {
      for (const id of orderIds) {
        await confirm(id);
        done.push(id);
      }
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
      if (done.length > 0) onConfirmed(done);
    }
  }

  return (
    <div className="k-seller-fixed-action">
      {failed ? (
        <p role="alert" className="k-seller-error">
          {t(locale, "seller.orders.failed")}
        </p>
      ) : null}
      <button type="button" className="k-seller-confirm" disabled={disabled} onClick={() => void run()}>
        {busy ? t(locale, "seller.orders.confirming") : t(locale, "seller.orders.confirmCount", { count: orderIds.length })}
      </button>
    </div>
  );
}
