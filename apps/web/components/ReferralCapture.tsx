"use client";

import { useEffect } from "react";
import { REFERRAL_KEY, encodeReferral } from "@/lib/pwa";

/** Saves the ?ref= code from a share link for 30 days. Malformed codes are ignored. */
export function ReferralCapture({ code }: { code: string | undefined }) {
  useEffect(() => {
    if (!code) return;
    const raw = encodeReferral(code.toUpperCase(), Date.now());
    if (raw !== null) window.localStorage.setItem(REFERRAL_KEY, raw);
  }, [code]);
  return null;
}
