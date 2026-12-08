"use client";

import { useEffect } from "react";

/** Registers the shell worker in production only, so dev HMR is never cached. */
export function PwaRegister() {
  useEffect(() => {
    if (process.env.NODE_ENV !== "production" || !("serviceWorker" in navigator)) return;
    navigator.serviceWorker.register("/sw.js").catch(() => {
      // Registration is optional: the storefront works without the worker, so a failure only means no offline cache.
    });
  }, []);
  return null;
}
